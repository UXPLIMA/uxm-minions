-- The tool a player actually gave a minion.
--
-- A minion held a material and nothing else: the tool was a drawing with a durability bar, and the
-- enchantments on the thing a player handed over went nowhere. This is the item itself, written the way the
-- item reader spells one, so a Fortune III pickaxe stays a Fortune III pickaxe across a restart.
--
-- The wear stays in its own table. How far a tool is worn is a fact about the work; what the tool is is a
-- fact about the item, and a minion that is given a new tool keeps neither of the other's numbers.
--
-- The item is text and not a blob. An operator reading this table during an incident can see what a minion
-- is holding, and a blob would make them start the plugin to find out.
CREATE TABLE IF NOT EXISTS {prefix}given_tool (
    minion_id  VARCHAR(36) NOT NULL,
    item       TEXT        NOT NULL,
    PRIMARY KEY (minion_id)
);
