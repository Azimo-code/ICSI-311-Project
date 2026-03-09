import AST.Token;
import java.util.LinkedList;
import java.util.Optional;

public class TokenManager {
    private LinkedList<Token> tokens;
    private int position = 0;

    public TokenManager(LinkedList<Token> tokens) {
        this.tokens = tokens;
    }

    public int getLine() {
    if(position >= tokens.size()){
        return -1;
    }
        return tokens.get(position).LineNumber;
    }

    public int getColumn() {
        if(position >= tokens.size()){
            return -1;
        }
        return tokens.get(position).ColumnNumber;
    }

    public boolean Done() {
    return position >= tokens.size();
    }

    public Optional<Token> MatchAndRemove(Token.TokenTypes t) {
        if (!Done() && tokens.get(position).Type == t) {
            Token token = tokens.get(position);
            position++;
            return Optional.of(token);
        }
        return Optional.empty();
    }

    public Optional<Token> Peek (int i) {
        int peekPos = position + i;
        if (peekPos >= 0 && peekPos < tokens.size()) {
            return Optional.of(tokens.get(peekPos));
        }
        return Optional.empty();
    }
}
