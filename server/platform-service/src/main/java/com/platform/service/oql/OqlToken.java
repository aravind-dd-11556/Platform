package com.platform.service.oql;

public record OqlToken(TokenType type, String value, int position) {

    public enum TokenType {
        // Keywords
        SELECT, FROM, WHERE, AND, OR, NOT,
        ORDER, BY, ASC, DESC, LIMIT, OFFSET,
        LIKE, IN, BETWEEN, IS, NULL,
        GROUP, HAVING,
        JOIN, INNER, LEFT, ON,

        // Aggregate function keywords
        COUNT, SUM, AVG, MAX, MIN,

        // Literals
        STRING_LITERAL, NUMBER_LITERAL, IDENTIFIER,

        // Symbols
        COMMA, DOT, STAR, LPAREN, RPAREN,

        // Operators
        EQ,         // =
        NEQ,        // != or <>
        GT,         // >
        LT,         // <
        GTE,        // >=
        LTE,        // <=

        EOF
    }
}
