import AST.*;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;

public class Lexer {
    private TextManager textManager;
    private static final HashMap<String, Token.TokenTypes> keywords = new HashMap<>();
    private static final HashMap<String, Token.TokenTypes> punctuations = new HashMap<>();
    private LinkedList<Integer> indentStack = new LinkedList<>();

    private int lineNumber = 1;
    private int characterPosition;

    public Lexer(String input) {
        this.textManager = new TextManager(input);
        System.out.println("Input : " + input);
        indentStack.push(0);

        keywords.put("unique", Token.TokenTypes.UNIQUE);
        keywords.put("var", Token.TokenTypes.VAR);

        punctuations.put("{", Token.TokenTypes.LEFTCURLY);
        punctuations.put("}", Token.TokenTypes.RIGHTCURLY);
        punctuations.put(",", Token.TokenTypes.COMMA);
        punctuations.put("[", Token.TokenTypes.LEFTBRACE);
        punctuations.put("]", Token.TokenTypes.RIGHTBRACE);
        punctuations.put(":", Token.TokenTypes.COLON);
        punctuations.put("!=", Token.TokenTypes.NOTEQUAL);
        punctuations.put("=", Token.TokenTypes.EQUAL);
        punctuations.put(".", Token.TokenTypes.DOT);
        punctuations.put("=>", Token.TokenTypes.YIELDS);
    }

    public LinkedList<Token> Lex() throws SyntaxErrorException {
        LinkedList<Token> tokens = new LinkedList<>();

        while (!textManager.isAtEnd()) {
            char c = textManager.PeekCharacter();

            if (Character.isLetter(c)) {
                tokens.add(readWord());
            } else if (Character.isDigit(c)) {
                tokens.add(readNumber());
            } else if (c == '\n') {
                textManager.GetCharacter();
                tokens.add(new Token(Token.TokenTypes.NEWLINE, lineNumber, characterPosition, "\\n"));
                Token indentToken;
                while ((indentToken = handleIndent(tokens)) != null) {
                    tokens.add(indentToken);
                }
            } else if (Character.isWhitespace(c)) {
                textManager.GetCharacter();
            } else {
                tokens.add(readPunctuation());
            }
        }
        tokens.add(new Token(Token.TokenTypes.NEWLINE, lineNumber, characterPosition, "\\n"));
        return tokens;
    }

    private Token readWord() throws SyntaxErrorException {
        String currentWord = "";
        while (!textManager.isAtEnd() && Character.isLetterOrDigit(textManager.PeekCharacter())) {
            currentWord += textManager.GetCharacter();
        }
        if (currentWord.isEmpty()) {
            throw new SyntaxErrorException("Empty word", 0, 0);
        }
        if (keywords.containsKey(currentWord)) {
            return new Token(keywords.get(currentWord), lineNumber, characterPosition, currentWord);
        } else {
            return new Token(Token.TokenTypes.IDENTIFIER, lineNumber, characterPosition, currentWord);
        }
    }

    private Token readNumber() throws SyntaxErrorException {
        StringBuilder number = new StringBuilder();
        boolean decimal = false;

        while (!textManager.isAtEnd()) {
            char c = textManager.PeekCharacter();

            if (Character.isDigit(c)) {
                number.append(textManager.GetCharacter());
            } else if (c == '.' && !decimal) {
                decimal = true;
                number.append(textManager.GetCharacter());
            } else {
                break;
            }
        }
        if (number.isEmpty()) {
            throw new SyntaxErrorException("Empty Number", 0, 0);
        }
        return new Token(Token.TokenTypes.NUMBER, 0, 0, number.toString());
    }

    private Token readPunctuation() throws SyntaxErrorException {
        if (textManager.isAtEnd()) {
            throw new SyntaxErrorException("Unexpected end of input.", 0, 0);
        }

        char firstChar = textManager.GetCharacter();
        String twoCharPunctuation = firstChar + (textManager.isAtEnd() ? "" : String.valueOf(textManager.PeekCharacter()));

        if (punctuations.containsKey(twoCharPunctuation)) {
            textManager.GetCharacter(); // Consume the second character
            return new Token(punctuations.get(twoCharPunctuation), lineNumber, characterPosition, twoCharPunctuation);
        }


        if (punctuations.containsKey(String.valueOf(firstChar))) {
            return new Token(punctuations.get(String.valueOf(firstChar)), lineNumber, characterPosition, String.valueOf(firstChar));
        }
        throw new SyntaxErrorException("Unexpected punctuation: " + firstChar, lineNumber, characterPosition);
    }

    private Token handleIndent(List<Token> tokens) throws SyntaxErrorException {
        int spaceCount = 0;
        int tabCount = 0;

        while (!textManager.isAtEnd()) {
            char c = textManager.PeekCharacter();
            if (c == ' ') {
                spaceCount++;
            } else if (c == '\t') {
                tabCount++;
            } else {
                break;
            }
            textManager.GetCharacter();
        }
        if(spaceCount % 4 != 0 && tabCount >= 0){
            throw new SyntaxErrorException("Syntax Error", lineNumber, characterPosition);
        }

        int convertedSpaces = spaceCount / 4;
        if (spaceCount % 4 != 0) {
            throw new SyntaxErrorException("Syntax Error" + lineNumber, lineNumber, convertedSpaces);
        }

        int currentIndent = tabCount + convertedSpaces;
        int previousIndent = indentStack.peek();

        if (currentIndent > previousIndent) {
            indentStack.push(currentIndent);
            tokens.add(new Token(Token.TokenTypes.INDENT, lineNumber, currentIndent, "INDENT"));
        } else if (currentIndent < previousIndent) {
            while (indentStack.peek() > currentIndent) {
                indentStack.pop();
                tokens.add(new Token(Token.TokenTypes.DEDENT, lineNumber, currentIndent, "DEDENT"));
            }
            if (indentStack.peek() != currentIndent) {
                throw new SyntaxErrorException("Indentation error at line " + lineNumber, lineNumber, currentIndent);
            }
        }
        return null;
    }
}

