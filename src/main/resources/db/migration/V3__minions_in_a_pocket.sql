-- A minion that is in somebody's inventory rather than in the world.
--
-- The pickup used to be a DELETE. The item carries the id and nothing else, on purpose, so a deleted row
-- meant that everything the row held was gone: a level ten minion came back down as a level one minion with
-- no fuel, no action count, no name, no suit and its output going back to the internal container. Five
-- places said the opposite. The message said "Nothing was lost", the panel said "The level, the fuel and
-- the stock stay with the id", the item class said a picked up minion keeps all three, and the brief closes
-- the whole pickup surface with "the state never leaves the database".
--
-- So it does not leave. A pickup moves the row here and a placement moves it back, in one transaction each
-- way. The columns are the minion's own, minus the two that only mean something while it stands somewhere:
-- the scope a cap counts it in, which is decided again where it is put down, and the block index, because
-- a minion in a pocket occupies no block and any number of them may be in one inventory.
--
-- The position it last stood at is kept. It costs one row either way and it is the answer to "where was
-- this before somebody picked it up", which is the question an operator asks about a minion a player says
-- has vanished.
CREATE TABLE IF NOT EXISTS {prefix}stored (
    id               VARCHAR(36)  NOT NULL,
    owner            VARCHAR(36)  NOT NULL,
    type             VARCHAR(32)  NOT NULL,
    level            INT          NOT NULL,
    world            VARCHAR(64)  NOT NULL,
    x                INT          NOT NULL,
    y                INT          NOT NULL,
    z                INT          NOT NULL,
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
    PRIMARY KEY (id)
);

-- The owner's own put away minions, for an operator tracing one a player says has gone.
CREATE INDEX {prefix}stored_owner ON {prefix}stored (owner);
