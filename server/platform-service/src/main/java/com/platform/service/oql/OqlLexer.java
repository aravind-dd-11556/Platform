package com.platform.service.oql;

import com.platform.service.oql.OqlToken.TokenType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class OqlLexer {

    private static final Map<String, TokenType> KEYWORDS = Map.ofEntries(
            Map.entry("SELECT", TokenType.SELECT),
            Map.entry("FROM", TokenType.FROM),
            Map.entry("WHERE", TokenType.WHERE),
            Map.entry("AND", TokenType.AND),
            Map.entry("OR", TokenType.OR),
            Map.entry("NOT", TokenType.NOT),
            Map.entry("ORDER", TokenType.ORDER),
            Map.entry("BY", TokenType.BY),
            Map.entry("ASC", TokenType.ASC),
            Map.entry("DESC", TokenType.DESC),
            Map.entry("LIMIT", TokenType.LIMIT),
            Map.entry("OFFSET", TokenType.OFFSET),
            Map.entry("LIKE", TokenType.LIKE),
            Map.entry("IN", TokenType.IN),
            Map.entry("BETWEEN", TokenType.BETWEEN),
            Map.entry("IS", TokenType.IS),
            Map.entry("NULL", TokenType.NULL),
            Map.entry("GROUP", TokenType.GROUP),
            Map.entry("HAVING", TokenType.HAVING),
            Map.entry("JOIN", TokenType.JOIN),
            Map.entry("INNER", TokenType.INNER),
            Map.entry("LEFT", TokenType.LEFT),
            Map.entry("ON", TokenType.ON),
            Map.entry("COUNT", TokenType.COUNT),
            Map.entry("SUM", TokenType.SUM),
            Map.entry("AVG", TokenType.AVG),
            Map.entry("MAX", TokenType.MAX),
            Map.entry("MIN", TokenType.MIN)
    );

    private final String input;
    private int pos;

    public OqlLexer(String input) {
        this.input = input;
        this.pos = 0;
    }

    public List<OqlToken> tokenize() {
        List<OqlToken> tokens = new ArrayList<>();

        while (pos < input.length()) {
            skipWhitespace();
            if (pos >= input.length()) break;

            char c = input.charAt(pos);
            int startPos = pos;

            if (c == '\'') {
                tokens.add(readStringLiteral());
            } else if (c == '*') {
                tokens.add(new OqlToken(TokenType.STAR, "*", pos++));
            } else if (c == ',') {
                tokens.add(new OqlToken(TokenType.COMMA, ",", pos++));
            } else if (c == '.') {
                tokens.add(new OqlToken(TokenType.DOT, ".", pos++));
            } else if (c == '(') {
                tokens.add(new OqlToken(TokenType.LPAREN, "(", pos++));
            } else if (c == ')') {
                tokens.add(new OqlToken(TokenType.RPAREN, ")", pos++));
            } else if (c == '=' ) {
                tokens.add(new OqlToken(TokenType.EQ, "=", pos++));
            } else if (c == '!' && peek() == '=') {
                tokens.add(new OqlToken(TokenType.NEQ, "!=", pos));
                pos += 2;
            } else if (c == '<' && peek() == '>') {
                tokens.add(new OqlToken(TokenType.NEQ, "<>", pos));
                pos += 2;
            } else if (c == '>' && peek() == '=') {
                tokens.add(new OqlToken(TokenType.GTE, ">=", pos));
                pos += 2;
            } else if (c == '<' && peek() == '=') {
                tokens.add(new OqlToken(TokenType.LTE, "<=", pos));
                pos += 2;
            } else if (c == '>') {
                tokens.add(new OqlToken(TokenType.GT, ">", pos++));
            } else if (c == '<') {
                tokens.add(new OqlToken(TokenType.LT, "<", pos++));
            } else if (Character.isDigit(c) || (c == '-' && pos + 1 < input.length() && Character.isDigit(input.charAt(pos + 1)))) {
                tokens.add(readNumber());
            } else if (Character.isLetter(c) || c == '_') {
                tokens.add(readIdentifierOrKeyword());
            } else {
                throw new OqlParseException("Unexpected character '" + c + "' at position " + pos);
            }
        }

        tokens.add(new OqlToken(TokenType.EOF, "", pos));
        return tokens;
    }

    private void skipWhitespace() {
        while (pos < input.length() && Character.isWhitespace(input.charAt(pos))) {
            pos++;
        }
    }

    private char peek() {
        return pos + 1 < input.length() ? input.charAt(pos + 1) : 0;
    }

    private OqlToken readStringLiteral() {
        int start = pos;
        pos++; // skip opening quote
        StringBuilder sb = new StringBuilder();
        while (pos < input.length()) {
            char c = input.charAt(pos);
            if (c == '\'') {
                if (peek() == '\'') {
                    sb.append('\'');
                    pos += 2; // escaped quote
                } else {
                    pos++; // closing quote
                    return new OqlToken(TokenType.STRING_LITERAL, sb.toString(), start);
                }
            } else {
                sb.append(c);
                pos++;
            }
        }
        throw new OqlParseException("Unterminated string literal starting at position " + start);
    }

    private OqlToken readNumber() {
        int start = pos;
        if (input.charAt(pos) == '-') pos++;
        while (pos < input.length() && (Character.isDigit(input.charAt(pos)) || input.charAt(pos) == '.')) {
            pos++;
        }
        return new OqlToken(TokenType.NUMBER_LITERAL, input.substring(start, pos), start);
    }

    private OqlToken readIdentifierOrKeyword() {
        int start = pos;
        while (pos < input.length() && (Character.isLetterOrDigit(input.charAt(pos)) || input.charAt(pos) == '_')) {
            pos++;
        }
        String word = input.substring(start, pos);
        TokenType keywordType = KEYWORDS.get(word.toUpperCase());
        if (keywordType != null) {
            return new OqlToken(keywordType, word, start);
        }
        return new OqlToken(TokenType.IDENTIFIER, word, start);
    }
}
