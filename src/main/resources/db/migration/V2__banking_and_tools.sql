-- Two numbers a minion carries that its own row does not.
--
-- Both are kept beside the minion rather than in it, the way the stock and the trust list are, because both
-- are optional: a server with banking off and durability off never writes a row here at all, and a minion
-- with no row reads as zero.

-- Money a sale paid into the minion instead of to its owner.
--
-- Banking is a reason to log in and it is never a cap: the minion keeps working, nothing is refused and
-- nothing is lost. The row is the money, so a minion that is picked up and put back down still holds it.
CREATE TABLE IF NOT EXISTS {prefix}bank (
    minion_id  VARCHAR(36) NOT NULL,
    amount     DOUBLE PRECISION NOT NULL,
    PRIMARY KEY (minion_id)
);

-- How far a minion has worn the tool its level draws it holding.
--
-- A running cost that cannot be paid away with cash. The count is points of damage, so it is read against
-- whatever the server says that material's durability is rather than against a number written here.
CREATE TABLE IF NOT EXISTS {prefix}tool (
    minion_id  VARCHAR(36) NOT NULL,
    used       INT         NOT NULL,
    PRIMARY KEY (minion_id)
);
