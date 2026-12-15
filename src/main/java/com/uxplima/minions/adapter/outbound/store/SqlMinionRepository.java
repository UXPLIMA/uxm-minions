package com.uxplima.minions.adapter.outbound.store;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.uxplima.minions.application.port.MinionRepository;
import com.uxplima.minions.domain.BlockPosition;
import com.uxplima.minions.domain.ChunkKey;
import com.uxplima.minions.domain.Destination;
import com.uxplima.minions.domain.Facing;
import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionId;
import com.uxplima.minions.domain.MinionName;
import com.uxplima.minions.domain.MinionTypeId;
import com.uxplima.minions.domain.fuel.FuelCharge;
import com.uxplima.minions.domain.limit.LimitScope;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.StatementBinder;
import org.jspecify.annotations.Nullable;

public final class SqlMinionRepository implements MinionRepository {

    private static final List<String> COLUMNS = List.of(
            "id",
            "owner",
            "type",
            "level",
            "world",
            "x",
            "y",
            "z",
            "chunk_x",
            "chunk_z",
            "facing",
            "display_name",
            "skin",
            "fuel_tier",
            "fuel_speed",
            "fuel_actions",
            "actions_done",
            "destination",
            "container_world",
            "container_x",
            "container_y",
            "container_z",
            "scope_kind",
            "scope_id");

    private static final List<String> STORED_COLUMNS = List.of(
            "id",
            "owner",
            "type",
            "level",
            "world",
            "x",
            "y",
            "z",
            "facing",
            "display_name",
            "skin",
            "fuel_tier",
            "fuel_speed",
            "fuel_actions",
            "actions_done",
            "destination",
            "container_world",
            "container_x",
            "container_y",
            "container_z");

    private final Database database;

    private final String table;

    private final String updateSql;

    private final String insertSql;

    private final String stored;

    private final String storedUpsert;

    public SqlMinionRepository(Database database, Tables tables) {
        this.database = Objects.requireNonNull(database, "database");
        Objects.requireNonNull(tables, "tables");
        this.table = tables.minion();
        this.updateSql = "UPDATE " + table + " SET "
                + "id = ?, owner = ?, type = ?, level = ?, world = ?, x = ?, y = ?, z = ?, chunk_x = ?,"
                + " chunk_z = ?, facing = ?, display_name = ?, skin = ?, fuel_tier = ?, fuel_speed = ?,"
                + " fuel_actions = ?, actions_done = ?, destination = ?, container_world = ?,"
                + " container_x = ?, container_y = ?, container_z = ?, scope_kind = ?, scope_id = ?"
                + " WHERE id = ?";
        this.insertSql = "INSERT INTO " + table + " ("
                + "id, owner, type, level, world, x, y, z, chunk_x, chunk_z, facing, display_name, skin,"
                + " fuel_tier, fuel_speed, fuel_actions, actions_done, destination, container_world,"
                + " container_x, container_y, container_z, scope_kind, scope_id"
                + ") VALUES ("
                + "?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?"
                + ")";
        this.stored = tables.stored();
        this.storedUpsert = database.dialect().upsert(stored, "id", STORED_COLUMNS);
    }

    @Override
    public Set<ChunkKey> occupiedChunks() {
        List<ChunkKey> rows = database.transaction(sql -> sql.query(
                "SELECT DISTINCT world, chunk_x, chunk_z FROM " + table,
                statement -> {},
                row -> new ChunkKey(row.getString("world"), row.getInt("chunk_x"), row.getInt("chunk_z"))));
        return new LinkedHashSet<>(rows);
    }

    @Override
    public List<Minion> inChunk(ChunkKey chunk) {
        Objects.requireNonNull(chunk, "chunk");
        return database.transaction(sql -> sql.query(
                "SELECT * FROM " + table + " WHERE world = ? AND chunk_x = ? AND chunk_z = ?",
                statement -> {
                    statement.setString(1, chunk.world());
                    statement.setInt(2, chunk.x());
                    statement.setInt(3, chunk.z());
                },
                SqlMinionRepository::toMinion));
    }

    @Override
    public Optional<Minion> byId(MinionId id) {
        Objects.requireNonNull(id, "id");
        return database.transaction(sql -> sql.queryFirst(
                "SELECT * FROM " + table + " WHERE id = ?",
                statement -> statement.setString(1, id.toString()),
                SqlMinionRepository::toMinion));
    }

    @Override
    public List<Minion> ownedBy(UUID owner) {
        Objects.requireNonNull(owner, "owner");
        return database.transaction(sql -> sql.query(
                "SELECT * FROM " + table + " WHERE owner = ?",
                statement -> statement.setString(1, owner.toString()),
                SqlMinionRepository::toMinion));
    }

    @Override
    public Optional<Minion> at(BlockPosition position) {
        Objects.requireNonNull(position, "position");
        return database.transaction(sql -> sql.queryFirst(
                "SELECT * FROM " + table + " WHERE world = ? AND x = ? AND y = ? AND z = ?",
                statement -> {
                    statement.setString(1, position.world());
                    statement.setInt(2, position.x());
                    statement.setInt(3, position.y());
                    statement.setInt(4, position.z());
                },
                SqlMinionRepository::toMinion));
    }

    @Override
    public void save(Minion minion) {
        Objects.requireNonNull(minion, "minion");
        LimitScope scope = scopeOf(minion.id()).orElseGet(() -> LimitScope.player(minion.owner()));
        StatementBinder row = binderFor(minion, scope);
        database.inTransaction(sql -> {
            int updated = sql.update(updateSql, statement -> {
                row.bind(statement);
                statement.setString(COLUMNS.size() + 1, minion.id().toString());
            });
            if (updated == 0) {
                sql.update(insertSql, row);
            }
        });
    }

    @Override
    public void remove(MinionId id) {
        Objects.requireNonNull(id, "id");
        database.inTransaction(sql -> sql.update(
                "DELETE FROM " + table + " WHERE id = ?", statement -> statement.setString(1, id.toString())));
    }

    @Override
    public void putAway(Minion minion) {
        Objects.requireNonNull(minion, "minion");
        database.inTransaction(sql -> {
            sql.update(storedUpsert, storedBinderFor(minion));
            sql.update(
                    "DELETE FROM " + table + " WHERE id = ?",
                    statement -> statement.setString(1, minion.id().toString()));
        });
    }

    @Override
    public Optional<Minion> takeOut(MinionId id) {
        Objects.requireNonNull(id, "id");
        return database.transaction(sql -> {
            Optional<Minion> kept = sql.queryFirst(
                    "SELECT * FROM " + stored + " WHERE id = ?",
                    statement -> statement.setString(1, id.toString()),
                    SqlMinionRepository::toMinion);
            if (kept.isPresent()) {
                sql.update(
                        "DELETE FROM " + stored + " WHERE id = ?", statement -> statement.setString(1, id.toString()));
            }
            return kept;
        });
    }

    @Override
    public List<Minion> storedOf(UUID owner) {
        Objects.requireNonNull(owner, "owner");
        return database.transaction(sql -> sql.query(
                "SELECT * FROM " + stored + " WHERE owner = ?",
                statement -> statement.setString(1, owner.toString()),
                SqlMinionRepository::toMinion));
    }

    @Override
    public int countInChunk(ChunkKey chunk) {
        Objects.requireNonNull(chunk, "chunk");
        return count(
                "SELECT COUNT(*) FROM " + table + " WHERE world = ? AND chunk_x = ? AND chunk_z = ?", statement -> {
                    statement.setString(1, chunk.world());
                    statement.setInt(2, chunk.x());
                    statement.setInt(3, chunk.z());
                });
    }

    @Override
    public int countOwnedBy(UUID owner) {
        Objects.requireNonNull(owner, "owner");
        return count(
                "SELECT COUNT(*) FROM " + table + " WHERE owner = ?",
                statement -> statement.setString(1, owner.toString()));
    }

    @Override
    public int countOwnedBy(UUID owner, MinionTypeId type) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(type, "type");
        return count("SELECT COUNT(*) FROM " + table + " WHERE owner = ? AND type = ?", statement -> {
            statement.setString(1, owner.toString());
            statement.setString(2, type.value());
        });
    }

    @Override
    public int countInScope(LimitScope scope) {
        Objects.requireNonNull(scope, "scope");
        return count("SELECT COUNT(*) FROM " + table + " WHERE scope_kind = ? AND scope_id = ?", statement -> {
            statement.setString(1, scope.kind().name());
            statement.setString(2, scope.id());
        });
    }

    @Override
    public void assignScope(MinionId id, LimitScope scope) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(scope, "scope");
        database.inTransaction(sql ->
                sql.update("UPDATE " + table + " SET scope_kind = ?, scope_id = ? WHERE id = ?", statement -> {
                    statement.setString(1, scope.kind().name());
                    statement.setString(2, scope.id());
                    statement.setString(3, id.toString());
                }));
    }

    @Override
    public Optional<Minion> facing(BlockPosition target) {
        Objects.requireNonNull(target, "target");
        return database.transaction(sql -> sql.queryFirst(
                "SELECT * FROM " + table + " WHERE world = ? AND y = ?"
                        + " AND ((x = ? AND z = ? AND facing = ?)"
                        + " OR (x = ? AND z = ? AND facing = ?)"
                        + " OR (x = ? AND z = ? AND facing = ?)"
                        + " OR (x = ? AND z = ? AND facing = ?))",
                statement -> {
                    statement.setString(1, target.world());
                    statement.setInt(2, target.y());
                    int at = 3;
                    for (Facing facing : Facing.values()) {
                        statement.setInt(at++, target.x() - facing.stepX());
                        statement.setInt(at++, target.z() - facing.stepZ());
                        statement.setString(at++, facing.name());
                    }
                },
                SqlMinionRepository::toMinion));
    }

    @Override
    public Optional<LimitScope> scopeOf(MinionId id) {
        return database.transaction(sql -> sql.queryFirst(
                "SELECT scope_kind, scope_id FROM " + table + " WHERE id = ?",
                statement -> statement.setString(1, id.toString()),
                row -> new LimitScope(
                        LimitScope.Kind.valueOf(row.getString("scope_kind")), row.getString("scope_id"))));
    }

    private int count(String sql, StatementBinder binder) {
        return database.transaction(tx -> tx.queryFirst(sql, binder, row -> row.getInt(1)))
                .orElse(0);
    }

    private static StatementBinder storedBinderFor(Minion minion) {
        return statement -> {
            statement.setString(1, minion.id().toString());
            statement.setString(2, minion.owner().toString());
            statement.setString(3, minion.type().value());
            statement.setInt(4, minion.level());
            statement.setString(5, minion.position().world());
            statement.setInt(6, minion.position().x());
            statement.setInt(7, minion.position().y());
            statement.setInt(8, minion.position().z());
            statement.setString(9, minion.facing().name());
            statement.setString(10, minion.name().map(MinionName::value).orElse(null));
            statement.setString(11, minion.skin());
            statement.setString(12, minion.fuel().tierId());
            statement.setInt(13, minion.fuel().speedPercent());
            statement.setInt(14, minion.fuel().remainingActions());
            statement.setLong(15, minion.actionsPerformed());
            statement.setString(16, minion.destination().name());
            BlockPosition container = minion.linkedContainer().orElse(null);
            statement.setString(17, container == null ? null : container.world());
            setIntOrNull(statement, 18, container == null ? null : container.x());
            setIntOrNull(statement, 19, container == null ? null : container.y());
            setIntOrNull(statement, 20, container == null ? null : container.z());
        };
    }

    private static StatementBinder binderFor(Minion minion, LimitScope scope) {
        return statement -> {
            statement.setString(1, minion.id().toString());
            statement.setString(2, minion.owner().toString());
            statement.setString(3, minion.type().value());
            statement.setInt(4, minion.level());
            statement.setString(5, minion.position().world());
            statement.setInt(6, minion.position().x());
            statement.setInt(7, minion.position().y());
            statement.setInt(8, minion.position().z());
            statement.setInt(9, minion.position().chunkX());
            statement.setInt(10, minion.position().chunkZ());
            statement.setString(11, minion.facing().name());
            statement.setString(12, minion.name().map(MinionName::value).orElse(null));
            statement.setString(13, minion.skin());
            statement.setString(14, minion.fuel().tierId());
            statement.setInt(15, minion.fuel().speedPercent());
            statement.setInt(16, minion.fuel().remainingActions());
            statement.setLong(17, minion.actionsPerformed());
            statement.setString(18, minion.destination().name());
            BlockPosition container = minion.linkedContainer().orElse(null);
            statement.setString(19, container == null ? null : container.world());
            setIntOrNull(statement, 20, container == null ? null : container.x());
            setIntOrNull(statement, 21, container == null ? null : container.y());
            setIntOrNull(statement, 22, container == null ? null : container.z());
            statement.setString(23, scope.kind().name());
            statement.setString(24, scope.id());
        };
    }

    private static void setIntOrNull(java.sql.PreparedStatement statement, int index, @Nullable Integer value)
            throws SQLException {
        if (value == null) {
            statement.setNull(index, java.sql.Types.INTEGER);
            return;
        }
        statement.setInt(index, value);
    }

    private static Minion toMinion(ResultSet row) throws SQLException {
        String containerWorld = row.getString("container_world");
        Optional<BlockPosition> container = containerWorld == null
                ? Optional.empty()
                : Optional.of(new BlockPosition(
                        containerWorld,
                        row.getInt("container_x"),
                        row.getInt("container_y"),
                        row.getInt("container_z")));
        String name = row.getString("display_name");
        return new Minion(
                MinionId.parse(row.getString("id")),
                UUID.fromString(row.getString("owner")),
                new MinionTypeId(row.getString("type")),
                row.getInt("level"),
                new BlockPosition(row.getString("world"), row.getInt("x"), row.getInt("y"), row.getInt("z")),
                Facing.parse(row.getString("facing")),
                name == null ? Optional.empty() : Optional.of(new MinionName(name)),
                row.getString("skin"),
                new FuelCharge(row.getString("fuel_tier"), row.getInt("fuel_speed"), row.getInt("fuel_actions")),
                row.getLong("actions_done"),
                Destination.parse(row.getString("destination")),
                container);
    }
}
