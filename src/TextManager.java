public class TextManager {
    private String input;
    private int position;

    public TextManager(String input) {
        this.input = input;
    }

    public boolean isAtEnd () {
        return position >= input.length();
    }

    public char PeekCharacter () {
        return PeekCharacter(0);
    }

    public char PeekCharacter (int dist){
        if(position >= input.length()) return '\0';
        return input.charAt(position + dist);
    }

    public char GetCharacter () {
        if (isAtEnd()) return '\0';
        return input.charAt(position++);
    }
}