package com.uxplima.minions.domain.upgrade;

import java.util.Objects;

public sealed interface Requirement {

    String message();

    record Money(String expression, String message) implements Requirement {
        public Money {
            Objects.requireNonNull(expression, "expression");
            Objects.requireNonNull(message, "message");
        }
    }

    record Item(String expression, String message) implements Requirement {
        public Item {
            Objects.requireNonNull(expression, "expression");
            Objects.requireNonNull(message, "message");
        }
    }

    record Placeholder(String expression, String message) implements Requirement {
        public Placeholder {
            Objects.requireNonNull(expression, "expression");
            Objects.requireNonNull(message, "message");
        }
    }

    record Permission(String node, String message) implements Requirement {
        public Permission {
            Objects.requireNonNull(node, "node");
            Objects.requireNonNull(message, "message");
            if (node.isBlank()) {
                throw new IllegalArgumentException("a permission requirement names a node");
            }
        }
    }

    record Actions(String expression, String message) implements Requirement {
        public Actions {
            Objects.requireNonNull(expression, "expression");
            Objects.requireNonNull(message, "message");
        }
    }
}
