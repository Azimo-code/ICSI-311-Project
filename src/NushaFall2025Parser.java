import AST.*;
import java.util.Optional;
import java.util.LinkedList;

public class NushaFall2025Parser {
    private TokenManager tokenManager;

    public NushaFall2025Parser() {
    }


    public Optional<Nusha> Nusha(LinkedList<Token> tokens) throws SyntaxErrorException {
        this.tokenManager = new TokenManager(tokens);

        Nusha nusha = new Nusha();
        nusha.definitions = definitions().orElse(new Definitions());
        nusha.variables = variables().orElse(new Variables());
        nusha.rules = rules().orElse(new Rules());

        return Optional.of(nusha);
    }

    //Variables = Variable*
    public Optional<Variables> variables() throws SyntaxErrorException {
        Variables vars = new Variables();

        while (!tokenManager.Done()) {
            while (!tokenManager.Done() &&
                    tokenManager.Peek(0).isPresent() &&
                    tokenManager.Peek(0).get().Type == Token.TokenTypes.NEWLINE) {
                tokenManager.MatchAndRemove(Token.TokenTypes.NEWLINE);
            }

            if (tokenManager.Done() ||
                    tokenManager.Peek(0).isEmpty() ||
                    tokenManager.Peek(0).get().Type != Token.TokenTypes.VAR) {
                break;
            }

            vars.variable.add(variable().orElseThrow(() ->
                    new SyntaxErrorException("Expected variable", tokenManager.getLine(), tokenManager.getColumn())
            ));
        }

        return Optional.of(vars);
    }

    //Variable = "var" IDENTIFIER ":" IDENTIFIER ( "[" NUMBER "]")? NEWLINE
    public Optional<Variable> variable() throws SyntaxErrorException {
        Variable v = new Variable();

        tokenManager.MatchAndRemove(Token.TokenTypes.VAR)
                .orElseThrow(() -> new SyntaxErrorException("Expected 'var'", tokenManager.getLine(), tokenManager.getColumn()));

        Token nameTok = tokenManager.MatchAndRemove(Token.TokenTypes.IDENTIFIER)
                .orElseThrow(() -> new SyntaxErrorException("Expected identifier", tokenManager.getLine(), tokenManager.getColumn()));
        v.variableName = nameTok.Value.orElse("");

        tokenManager.MatchAndRemove(Token.TokenTypes.COLON)
                .orElseThrow(() -> new SyntaxErrorException("Expected ':'", tokenManager.getLine(), tokenManager.getColumn()));

        Token typeTok = tokenManager.MatchAndRemove(Token.TokenTypes.IDENTIFIER)
                .orElseThrow(() -> new SyntaxErrorException("Expected type identifier", tokenManager.getLine(), tokenManager.getColumn()));
        v.type = typeTok.Value.orElse("");

        if (tokenManager.Peek(0).isPresent() &&
                tokenManager.Peek(0).get().Type == Token.TokenTypes.LEFTBRACE) {

            tokenManager.MatchAndRemove(Token.TokenTypes.LEFTBRACE);

            Token numTok = tokenManager.MatchAndRemove(Token.TokenTypes.NUMBER)
                    .orElseThrow(() -> new SyntaxErrorException("Expected number", tokenManager.getLine(), tokenManager.getColumn()));
            v.size = Optional.of(numTok.Value.orElse(""));

            tokenManager.MatchAndRemove(Token.TokenTypes.RIGHTBRACE)
                    .orElseThrow(() -> new SyntaxErrorException("Expected closing brace", tokenManager.getLine(), tokenManager.getColumn()));
        } else {
            v.size = Optional.empty();
        }

        tokenManager.MatchAndRemove(Token.TokenTypes.NEWLINE)
                .orElseThrow(() -> new SyntaxErrorException("Expected newline", tokenManager.getLine(), tokenManager.getColumn()));

        return Optional.of(v);
    }

    //Definitions = Definition*
    public Optional<Definitions> definitions() throws SyntaxErrorException {
        Definitions defs = new Definitions();
        while (!tokenManager.Done()) {
            while (!tokenManager.Done() &&
                    tokenManager.Peek(0).isPresent() &&
                    tokenManager.Peek(0).get().Type == Token.TokenTypes.NEWLINE) {
                tokenManager.MatchAndRemove(Token.TokenTypes.NEWLINE);
            }

            if (tokenManager.Done() ||
                    tokenManager.Peek(0).isEmpty() ||
                    tokenManager.Peek(0).get().Type != Token.TokenTypes.IDENTIFIER) {
                break;
            }

            defs.definition.add(definition().orElseThrow(() ->
                    new SyntaxErrorException("Expected Definition", tokenManager.getLine(), tokenManager.getColumn())
            ));
        }
        return Optional.of(defs);
    }

    //Definition = IDENTIFIER "=" (Choices | Struct ) NEWLINE
    public Optional<Definition> definition() throws SyntaxErrorException {
        Definition def = new Definition();

        Token nameTok = tokenManager.MatchAndRemove(Token.TokenTypes.IDENTIFIER)
                .orElseThrow(() -> new SyntaxErrorException(
                        "Expected definition name",
                        tokenManager.getLine(),
                        tokenManager.getColumn()
                ));
        def.definitionName = nameTok.Value.orElse("");

        tokenManager.MatchAndRemove(Token.TokenTypes.EQUAL)
                .orElseThrow(() -> new SyntaxErrorException(
                        "Expected '=' after definition name",
                        tokenManager.getLine(),
                        tokenManager.getColumn()
                ));

        if (!tokenManager.Done() &&
                tokenManager.Peek(0).isPresent() &&
                tokenManager.Peek(0).get().Type == Token.TokenTypes.LEFTBRACE) {

            def.nstruct = struct();
            def.choices = Optional.empty();
        } else {
            def.choices = choices();
            def.nstruct = Optional.empty();
        }

        tokenManager.MatchAndRemove(Token.TokenTypes.NEWLINE)
                .orElseThrow(() -> new SyntaxErrorException(
                        "Expected newline at end of definition",
                        tokenManager.getLine(),
                        tokenManager.getColumn()
                ));
        return Optional.of(def);
    }

    //Struct = "[" Entry ( "," Entry )*  "]"
    public Optional<NStruct> struct() throws SyntaxErrorException {
        NStruct struct = new NStruct();

        if (tokenManager.MatchAndRemove(Token.TokenTypes.LEFTBRACE).isEmpty()) {
            throw new SyntaxErrorException("Expected '[' at start of struct",
                    tokenManager.getLine(), tokenManager.getColumn());
        }

        Optional<Entry> firstEntry = entry();
        if (firstEntry.isEmpty()) {
            throw new SyntaxErrorException("Expected entry inside struct",
                    tokenManager.getLine(), tokenManager.getColumn());
        }
        struct.entry.add(firstEntry.get());

        while (tokenManager.Peek(0).isPresent() &&
                tokenManager.Peek(0).get().Type == Token.TokenTypes.COMMA) {

            tokenManager.MatchAndRemove(Token.TokenTypes.COMMA);

            Optional<Entry> nextEntry = entry();
            if (nextEntry.isEmpty()) {
                throw new SyntaxErrorException("Expected entry after ',' in struct",
                        tokenManager.getLine(), tokenManager.getColumn());
            }
            struct.entry.add(nextEntry.get());
        }

        if (tokenManager.MatchAndRemove(Token.TokenTypes.RIGHTBRACE).isEmpty()) {
            throw new SyntaxErrorException("Expected ']' at end of struct",
                    tokenManager.getLine(), tokenManager.getColumn());
        }

        return Optional.of(struct);
    }

    //Choices = "{" IDENTIFIER ( "," IDENTIFIER )*  "}"
    public Optional<Choices> choices() throws SyntaxErrorException {
        Choices choices = new Choices();

        if (tokenManager.MatchAndRemove(Token.TokenTypes.LEFTCURLY).isEmpty())
            throw new SyntaxErrorException("Expected '{'",
                    tokenManager.getLine(),
                    tokenManager.getColumn());

        Optional<Token> firstId = tokenManager.MatchAndRemove(Token.TokenTypes.IDENTIFIER);
        if (firstId.isEmpty())
            throw new SyntaxErrorException("Expected identifier after '{'",
                    tokenManager.getLine(),
                    tokenManager.getColumn());
        choices.choice.add(firstId.get().Value.orElse(""));

        while (tokenManager.MatchAndRemove(Token.TokenTypes.COMMA).isPresent()) {
            Optional<Token> nextId = tokenManager.MatchAndRemove(Token.TokenTypes.IDENTIFIER);
            if (nextId.isEmpty())
                throw new SyntaxErrorException("Expected identifier after ','",
                        tokenManager.getLine(),
                        tokenManager.getColumn());
            choices.choice.add(nextId.get().Value.orElse(""));
        }

        if (tokenManager.MatchAndRemove(Token.TokenTypes.RIGHTCURLY).isEmpty())
            throw new SyntaxErrorException("Expected '}'",
                    tokenManager.getLine(),
                    tokenManager.getColumn());

        return Optional.of(choices);
    }

    //Entry = "unique"? IDENTIFIER IDENTIFIER
    public Optional<Entry> entry() throws SyntaxErrorException {
        Entry entry = new Entry();

        entry.unique = false;
        if (tokenManager.Peek(0).isPresent() &&
                tokenManager.Peek(0).get().Type == Token.TokenTypes.UNIQUE) {
            tokenManager.MatchAndRemove(Token.TokenTypes.UNIQUE);
            entry.unique = true;
        }

        Optional<Token> typeToken = tokenManager.MatchAndRemove(Token.TokenTypes.IDENTIFIER);
        if (typeToken.isEmpty()) {
            throw new SyntaxErrorException("Expected entry type", tokenManager.getLine(), tokenManager.getColumn());
        }
        entry.type = typeToken.get().Value.orElse("");

        Optional<Token> nameToken = tokenManager.MatchAndRemove(Token.TokenTypes.IDENTIFIER);
        if (nameToken.isEmpty()) {
            throw new SyntaxErrorException("Expected entry name", tokenManager.getLine(), tokenManager.getColumn());
        }
        entry.name = nameToken.get().Value.orElse("");

        return Optional.of(entry);
    }

    //Rules = Rule*
    public Optional<Rules> rules() throws SyntaxErrorException {
        Rules rules = new Rules();

        while (!tokenManager.Done()) {
            while (!tokenManager.Done() &&
                    tokenManager.Peek(0).isPresent() &&
                    tokenManager.Peek(0).get().Type == Token.TokenTypes.NEWLINE) {
                tokenManager.MatchAndRemove(Token.TokenTypes.NEWLINE);
            }

            if (tokenManager.Done() ||
                    tokenManager.Peek(0).isEmpty()) {
                break;
            }

            rules.rule.add(rule().orElseThrow(() ->
                    new SyntaxErrorException("Expected rule",
                            tokenManager.getLine(),
                            tokenManager.getColumn())
            ));
        }

        return Optional.of(rules);
    }

    // Rule = Expression ("=>" NEWLINE INDENT Expression* DEDENT)?
    public Optional<Rule> rule() throws SyntaxErrorException {
        Rule rule = new Rule();

        rule.expression = expression().orElseThrow(() ->
                new SyntaxErrorException("Expected expression",
                        tokenManager.getLine(),
                        tokenManager.getColumn()));

        if (tokenManager.Peek(0).isEmpty() ||
                tokenManager.Peek(0).get().Type != Token.TokenTypes.YIELDS) {
            return Optional.of(rule);
        }

        tokenManager.MatchAndRemove(Token.TokenTypes.YIELDS)
                .orElseThrow(() ->
                        new SyntaxErrorException("Expected '=>' after expression",
                                tokenManager.getLine(),
                                tokenManager.getColumn()));

        tokenManager.MatchAndRemove(Token.TokenTypes.NEWLINE)
                .orElseThrow(() ->
                        new SyntaxErrorException("Expected newline after '=>'",
                                tokenManager.getLine(),
                                tokenManager.getColumn()));

        tokenManager.MatchAndRemove(Token.TokenTypes.INDENT)
                .orElseThrow(() ->
                        new SyntaxErrorException("Expected INDENT after newline",
                                tokenManager.getLine(),
                                tokenManager.getColumn()));

        while (!tokenManager.Done()
                && tokenManager.Peek(0).isPresent()
                && tokenManager.Peek(0).get().Type != Token.TokenTypes.DEDENT) {

            while (!tokenManager.Done()
                    && tokenManager.Peek(0).isPresent()
                    && tokenManager.Peek(0).get().Type == Token.TokenTypes.NEWLINE) {
                tokenManager.MatchAndRemove(Token.TokenTypes.NEWLINE);
            }

            if (tokenManager.Done()
                    || tokenManager.Peek(0).isEmpty()
                    || tokenManager.Peek(0).get().Type == Token.TokenTypes.DEDENT) {
                break;
            }

            if (tokenManager.Peek(0).get().Type == Token.TokenTypes.IDENTIFIER) {
                var expr = expression();
                expr.ifPresent(e -> rule.thens.add(e));
            } else {
                break;
            }
        }

        tokenManager.MatchAndRemove(Token.TokenTypes.DEDENT)
                .orElseThrow(() ->
                        new SyntaxErrorException("Expected DEDENT at end of 'then' block",
                                tokenManager.getLine(),
                                tokenManager.getColumn()));

        return Optional.of(rule);
    }

    // Expression = VariableReference Op VariableReference
    public Optional<Expression> expression() throws SyntaxErrorException {
        while (!tokenManager.Done() &&
                tokenManager.Peek(0).isPresent() &&
                tokenManager.Peek(0).get().Type == Token.TokenTypes.NEWLINE) {
            tokenManager.MatchAndRemove(Token.TokenTypes.NEWLINE);
        }

        if (tokenManager.Peek(0).isEmpty() ||
                tokenManager.Peek(0).get().Type != Token.TokenTypes.IDENTIFIER) {
            return Optional.empty(); // not an expression start
        }

        Expression expression = new Expression();

        expression.left = variableReference().orElseThrow(() ->
                new SyntaxErrorException("Expected left variable",
                        tokenManager.getLine(), tokenManager.getColumn()));

        expression.op = op().orElseThrow(() ->
                new SyntaxErrorException("Expected operator '=' or '!='",
                        tokenManager.getLine(), tokenManager.getColumn()));

        expression.right = variableReference().orElseThrow(() ->
                new SyntaxErrorException("Expected right variable",
                        tokenManager.getLine(), tokenManager.getColumn()));

        return Optional.of(expression);
    }

    //Op = "=" | "!="
    public Optional<Op>op() throws SyntaxErrorException {
        if (tokenManager.Peek(0).isEmpty()) {
            throw new SyntaxErrorException(
                    "Expected operator '=' or '!='",
                    tokenManager.getLine(),
                    tokenManager.getColumn()
            );
        }

        Token opToken = tokenManager.Peek(0).get();
        Op op = new Op();

        if (opToken.Type == Token.TokenTypes.EQUAL) {
            tokenManager.MatchAndRemove(Token.TokenTypes.EQUAL);
            op.type = Op.OpTypes.Equal;
        } else if (opToken.Type == Token.TokenTypes.NOTEQUAL) {
            tokenManager.MatchAndRemove(Token.TokenTypes.NOTEQUAL);
            op.type = Op.OpTypes.NotEqual;
        } else {
            throw new SyntaxErrorException(
                    "Expected operator '=' or '!='",
                    tokenManager.getLine(),
                    tokenManager.getColumn()
            );
        }

        return Optional.of(op);
    }

    //VariableReference = IDENTIFIER  VRModifier?
    public Optional<VariableReference>variableReference() throws SyntaxErrorException {
        VariableReference varRef = new VariableReference();

        Token nameToken = tokenManager.MatchAndRemove(Token.TokenTypes.IDENTIFIER)
                .orElseThrow(() -> new SyntaxErrorException(
                        "Expected variable name",
                        tokenManager.getLine(),
                        tokenManager.getColumn()
                ));
        varRef.variableName = nameToken.Value.orElse("");
        varRef.vrmodifier = vrmodifier();
        return Optional.of(varRef);
    }

    //VRModifier = "." IDENTIFIER VRModifier? | ( "[" NUMBER "]") VRModifier?
    public Optional<VRModifier>vrmodifier() throws SyntaxErrorException {
        if (tokenManager.Peek(0).isEmpty()) return Optional.empty();

        Token next = tokenManager.Peek(0).get();
        VRModifier mod = new VRModifier();

        if (next.Type == Token.TokenTypes.DOT) {
            tokenManager.MatchAndRemove(Token.TokenTypes.DOT);
            Token idToken = tokenManager.MatchAndRemove(Token.TokenTypes.IDENTIFIER)
                    .orElseThrow(() -> new SyntaxErrorException(
                            "Expected identifier after '.'",
                            tokenManager.getLine(),
                            tokenManager.getColumn()
                    ));
            mod.dot = true;
            mod.part = Optional.of(idToken.Value.orElse(""));
            mod.vrmodifier = vrmodifier(); // recursively parse further modifiers
            return Optional.of(mod);
        } else if (next.Type == Token.TokenTypes.LEFTBRACE) { // "[" NUMBER "]"
            tokenManager.MatchAndRemove(Token.TokenTypes.LEFTBRACE);
            Token numToken = tokenManager.MatchAndRemove(Token.TokenTypes.NUMBER)
                    .orElseThrow(() -> new SyntaxErrorException(
                            "Expected number inside brackets",
                            tokenManager.getLine(),
                            tokenManager.getColumn()
                    ));
            mod.dot = false;
            mod.size = numToken.Value.orElse("");
            tokenManager.MatchAndRemove(Token.TokenTypes.RIGHTBRACE)
                    .orElseThrow(() -> new SyntaxErrorException(
                            "Expected ']' after number",
                            tokenManager.getLine(),
                            tokenManager.getColumn()
                    ));
            mod.vrmodifier = vrmodifier();
            return Optional.of(mod);
        }
        return Optional.empty();
    }
}

