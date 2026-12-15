-- The placed minions, and everything that belongs to one.
--
-- The state is a row and never an item. A minion dropped in lava is a row an administrator restores and
-- not money that vanished with no record, and an item that carries a live id a second time is refused
-- rather than duplicating a minion. That is why every table here keys on the identity and never on a
-- coordinate: every product in this market keys a minion by the block it stands on, which is why not one
-- of them can trace a minion that was moved, picked up or lost.
--
-- The table names carry a prefix, because two servers may share one database.

-- One row per placed minion.
--
-- fuel_tier, fuel_speed and fuel_actions are the item that is burning now: which grade it is, the
-- percentage it takes off an action and how many actions are left in it. A budget in actions is what makes
-- fuel impossible to drain while nothing happens.
--
-- scope_kind and scope_id are the unit the caps count in: an island where the claim seam named one, and
-- the player otherwise. They are stored rather than worked out on every count, because working them out
-- means asking a third party claim API once per placed minion, on a placement a player is waiting for.
CREATE TABLE IF NOT EXISTS {prefix}minion (
    id               VARCHAR(36)  NOT NULL,
    owner            VARCHAR(36)  NOT NULL,
    type             VARCHAR(32)  NOT NULL,
    level            INT          NOT NULL,
    world            VARCHAR(64)  NOT NULL,
    x                INT          NOT NULL,
    y                INT          NOT NULL,
    z                INT          NOT NULL,
    chunk_x          INT          NOT NULL,
    chunk_z          INT          NOT NULL,
    facing           VARCHAR(8)   NOT NULL,
    display_name     VARCHAR(32)  NULL,
    skin             VARCHAR(32)  NOT NULL,
    fuel_tier        VARCHAR(32)  NOT NULL,
    fuel_speed       INT          NOT NULL,
    fuel_actions     INT          NOT NULL,
    actions_done     BIGINT       NOT NULL,
    destination      VARCHAR(16)  NOT NULL,
    container_world  VARCHAR(64)  NULL,
    container_x      INT          NULL,
    container_y      INT          NULL,
    container_z      INT          NULL,
    scope_kind       VARCHAR(8)   NOT NULL,
    scope_id         VARCHAR(64)  NOT NULL,
    PRIMARY KEY (id)
);

-- The walk visits chunks, so the chunk is the index it walks.
CREATE INDEX {prefix}minion_chunk ON {prefix}minion (world, chunk_x, chunk_z);

-- The owner's own list, and the per player counts the caps read.
CREATE INDEX {prefix}minion_owner ON {prefix}minion (owner);

-- The per island count. A cap per island is a cap per island only if this is one query.
CREATE INDEX {prefix}minion_scope ON {prefix}minion (scope_kind, scope_id);

-- One block holds one minion, and the database is what makes that true rather than a check that races.
CREATE UNIQUE INDEX {prefix}minion_block ON {prefix}minion (world, x, y, z);

-- The virtual contents of one minion. The stock is here and never in the block beside it, so a broken,
-- replaced or unloaded chest costs no item.
CREATE TABLE IF NOT EXISTS {prefix}stock (
    minion_id  VARCHAR(36) NOT NULL,
    material   VARCHAR(64) NOT NULL,
    amount     INT         NOT NULL,
    PRIMARY KEY (minion_id, material)
);

-- The materials one minion has been told to stop collecting. A deny list, because a player opens the
-- storage window to stop one material and expects everything else to carry on.
CREATE TABLE IF NOT EXISTS {prefix}filter (
    minion_id  VARCHAR(36) NOT NULL,
    material   VARCHAR(64) NOT NULL,
    PRIMARY KEY (minion_id, material)
);

-- Who may use a minion they do not own.
CREATE TABLE IF NOT EXISTS {prefix}trust (
    minion_id  VARCHAR(36) NOT NULL,
    player_id  VARCHAR(36) NOT NULL,
    PRIMARY KEY (minion_id, player_id)
);

-- What each minion produced and what each seller paid.
--
-- An earnings ledger and not a place and break log. The best log in this market has two event types, and
-- the number an operator needs when the economy breaks is the one nobody records.
--
-- kind is PRODUCED or PAID. A produced row carries the material and the amount; a paid row carries money.
CREATE TABLE IF NOT EXISTS {prefix}ledger (
    minion_id  VARCHAR(36) NOT NULL,
    owner      VARCHAR(36) NOT NULL,
    kind       VARCHAR(16) NOT NULL,
    material   VARCHAR(64) NOT NULL,
    amount     INT         NOT NULL,
    money      DOUBLE PRECISION NOT NULL,
    at_millis  BIGINT      NOT NULL
);

CREATE INDEX {prefix}ledger_owner ON {prefix}ledger (owner, at_millis);

CREATE INDEX {prefix}ledger_minion ON {prefix}ledger (minion_id, at_millis);

-- Who moved a minion, and every attempt that was refused. Separate from the ledger on purpose: the ledger
-- answers where the money came from and this answers who moved this minion.
CREATE TABLE IF NOT EXISTS {prefix}audit (
    minion_id  VARCHAR(36)  NOT NULL,
    actor      VARCHAR(36)  NOT NULL,
    kind       VARCHAR(24)  NOT NULL,
    detail     VARCHAR(255) NOT NULL,
    at_millis  BIGINT       NOT NULL
);

CREATE INDEX {prefix}audit_minion ON {prefix}audit (minion_id, at_millis);

-- The extra slots an administrator granted one player. Added to the total and to nothing else.
CREATE TABLE IF NOT EXISTS {prefix}grant (
    player_id  VARCHAR(36) NOT NULL,
    slots      INT         NOT NULL,
    PRIMARY KEY (player_id)
);
