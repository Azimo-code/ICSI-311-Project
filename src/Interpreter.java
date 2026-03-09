import AST.*;
import java.util.*;

public class Interpreter {

    private HashMap<String, String[]> definitionsMap = new HashMap<>();
    private HashMap<String, VariableInstance[]> variableArrays = new HashMap<>();
    private HashMap<String, StructureInstance[]> structureArrays = new HashMap<>();

    public static class VariableInstance {
        private String definitionName;
        private int valueIndex = 0;
        private ArrayList<VariableInstance> uniqueWith = new ArrayList<>();

        public VariableInstance(String definitionName) {
            this.definitionName = definitionName;
        }

        public int getValueIndex() {
            return valueIndex;
        }

        public void setValueIndex(int index) {
            this.valueIndex = index;
        }

        public void addUniqueConstraint(VariableInstance other) {
            uniqueWith.add(other);
        }

        public ArrayList<VariableInstance> getUniqueWith() {
            return uniqueWith;
        }
    }

    public static class StructureInstance {
        private HashMap<String, VariableInstance> fields = new HashMap<>();

        public void addField(String name, VariableInstance instance) {
            fields.put(name, instance);
        }

        public VariableInstance getField(String name) {
            return fields.get(name);
        }

        public HashMap<String, VariableInstance> getFields() {
            return fields;
        }
    }

    public void Interpret(Nusha tree) throws Exception {
        loadDefinitions(tree);
        loadVariables(tree);
        printAll();
    }

    private void loadDefinitions(Nusha tree) {
        for (Definition def : tree.definitions.definition) {
            if (def.choices.isPresent()) {
                var choices = def.choices.get().choice;
                definitionsMap.put(def.definitionName, choices.toArray(new String[0]));
            }
        }
    }

    private void loadVariables(Nusha tree) {
        for (Variable v : tree.variables.variable) {
            if (v.size.isEmpty()) {
                VariableInstance instance = new VariableInstance(v.type);
                variableArrays.put(v.variableName, new VariableInstance[]{ instance });
            } else {
                int count = Integer.parseInt(v.size.get());
                StructureInstance[] structs = new StructureInstance[count];
                for (int i = 0; i < count; i++) {
                    structs[i] = buildStructure(v.type, tree);
                }
                structureArrays.put(v.variableName, structs);
            }
        }
    }

    private StructureInstance buildStructure(String structName, Nusha tree) {
        StructureInstance instance = new StructureInstance();
        NStruct structDef = findStruct(structName, tree);
        for (Entry entry : structDef.entry) {
            VariableInstance var = new VariableInstance(entry.type);
            instance.addField(entry.name, var);
        }
        return instance;
    }

    private NStruct findStruct(String name, Nusha tree) {
        for (Definition def : tree.definitions.definition) {
            if (def.definitionName.equals(name) && def.nstruct.isPresent()) {
                return def.nstruct.get();
            }
        }
        throw new RuntimeException("Struct not found: " + name);
    }

    private void printAll() {
        for (String name : structureArrays.keySet()) {
            StructureInstance[] arr = structureArrays.get(name);
            for (int i = 0; i < arr.length; i++) {
                for (var field : arr[i].getFields().entrySet()) {
                    String def = field.getValue().definitionName;
                    int idx = field.getValue().getValueIndex();
                    String value = definitionsMap.get(def)[idx];
                    System.out.println(name + "[" + i + "]." + field.getKey() + " = " + value);
                }
                System.out.println();
            }
        }
    }

    private boolean checkUnique(VariableInstance var) {
        int idx = var.getValueIndex();
        for (VariableInstance other : var.getUniqueWith()) {
            if (other.getValueIndex() == idx) return false;
        }
        return true;
    }

    private void generatePermutations() {
    }
}
