package org.example.scpi;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

/**
 * Модель SCPI-прибора, загружаемая из XML-описания.
 * Хранит состояние и реестр команд, исполняет команды и возвращает ответ.
 */
public class SCPIdevice {

    private final String name;
    private final Map<String, Command> commands = new LinkedHashMap<>();
    private final Map<String, StateVariable> state = new LinkedHashMap<>();

    private final Random noise = new Random();

    /** Загрузка из classpath: "/devices/psu.xml" */
    public SCPIdevice(String resourcePath) throws Exception {
        this(open(resourcePath));
    }

    /** Загрузка из готового потока — удобно для тестов и внешних файлов. */
    public SCPIdevice(InputStream in) throws Exception {
        Document doc = DocumentBuilderFactory.newInstance()
                .newDocumentBuilder().parse(in);

        Element root = doc.getDocumentElement();
        this.name = root.getAttribute("name");

        loadState(root);
        loadCommands(root);
    }

    private static InputStream open(String path) {
        InputStream in = SCPIdevice.class.getResourceAsStream(path);
        if (in == null) {
            throw new IllegalArgumentException("Не найден файл прибора: " + path);
        }
        return in;
    }

    // ---------- загрузка из XML ----------

    private void loadState(Element root) {
        NodeList vars = root.getElementsByTagName("variable");
        for (int i = 0; i < vars.getLength(); i++) {
            Element e = (Element) vars.item(i);
            state.put(e.getAttribute("name"),
                    new StateVariable(e.getAttribute("type"), e.getAttribute("value")));
        }
    }

    private void loadCommands(Element root) {
        NodeList list = root.getElementsByTagName("command");
        for (int i = 0; i < list.getLength(); i++) {
            Element e = (Element) list.item(i);
            String pattern = e.getAttribute("pattern");
            Element response = child(e, "response");
            Element action = child(e, "action");
            commands.put(normalize(pattern), new Command(
                    pattern,
                    response == null ? null : response.getTextContent().trim(),
                    action == null ? null : action.getTextContent().trim()));
        }
    }

    private static Element child(Element parent, String tagName) {
        NodeList nl = parent.getElementsByTagName(tagName);
        return nl.getLength() > 0 ? (Element) nl.item(0) : null;
    }

    // ---------- исполнение команд ----------

    /**
     * Точка входа для SCPIHandler: исполняет команду,
     * возвращает строку ответа или null (команда-действие без ответа).
     */
    public String execute(String input) {
        Command cmd = lookup(input);
        if (cmd == null) {
            return "ERROR:unknown command";
        }
        if (cmd.action != null) {
            applyAction(cmd, input);
        }
        return buildResponse(cmd);
    }

    private Command lookup(String input) {
        String norm = normalize(input);
        for (Command c : commands.values()) {
            if (matches(c.pattern, norm)) {
                return c;
            }
        }
        return null;
    }

    /** Сопоставление паттерна с вводом: регистр не важен, {параметр} — любое значение. */
    private boolean matches(String pattern, String normInput) {
        String[] p = pattern.trim().split("\\s+");
        String[] in = normInput.split("\\s+");
        if (p.length != in.length) {
            return false;
        }
        for (int i = 0; i < p.length; i++) {
            String token = p[i];
            boolean isParam = token.startsWith("{") && token.endsWith("}");
            if (!isParam && !token.equalsIgnoreCase(in[i])) {
                return false;
            }
        }
        return true;
    }

    private static String normalize(String s) {
        return s.trim().replaceAll("\\s+", " ");
    }

    // ---------- действия и ответы ----------

    private void applyAction(Command cmd, String input) {
        String arg = extractArg(cmd.pattern, input);
        switch (cmd.action) {
            case "set_voltage_set":
                state.get("voltage_set").setDouble(arg);
                break;
            case "set_current_set":
                state.get("current_set").setDouble(arg);
                break;
            case "set_output":
                state.get("output_on").setBoolean(arg);
                break;
            case "reset":
                state.get("voltage_set").setDouble("0.0");
                state.get("current_set").setDouble("0.1");
                state.get("output_on").setBoolean("false");
                break;
            case "measure_voltage": {
                double set = state.get("voltage_set").asDouble();
                boolean on = state.get("output_on").getBoolean();
                double measured = (on ? set : 0.0) + (noise.nextDouble() - 0.5) * 0.002;
                state.get("meas_voltage").setDouble(String.valueOf(measured));
                break;
            }
            case "measure_current": {
                boolean outOn = state.get("output_on").getBoolean();
                double i = outOn ? 0.15 : 0.0;   // условная нагрузка 150 мА
                state.get("meas_current").setDouble(String.valueOf(i));
                break;
            }
            default:
                break;
        }
    }

    private String buildResponse(Command cmd) {
        String r = cmd.response;
        if (r == null) {
            return null;   // команда без ответа
        }
        if (r.startsWith("state:")) {
            return state.get(r.substring("state:".length()).trim()).asString();
        }
        return r;
    }

    /** Вырезает значение параметра: pattern "VOLT {value}", input "VOLT 3.3" → "3.3". */
    private static String extractArg(String pattern, String input) {
        String[] p = pattern.trim().split("\\s+");
        String[] in = normalize(input).split("\\s+");
        for (int i = 0; i < p.length; i++) {
            if (p[i].startsWith("{") && p[i].endsWith("}")) {
                return in[i];
            }
        }
        return null;
    }

    // ---------- вспомогательные классы ----------

    private static class Command {
        final String pattern;
        final String response;
        final String action;

        Command(String pattern, String response, String action) {
            this.pattern = pattern;
            this.response = response;
            this.action = action;
        }
    }

    private static class StateVariable {
        final String type;
        private double doubleValue;
        private boolean boolValue;

        StateVariable(String type, String value) {
            this.type = type;
            if ("bool".equals(type)) {
                boolValue = Boolean.parseBoolean(value);
            } else {
                doubleValue = Double.parseDouble(value);
            }
        }

        void setDouble(String v)  { doubleValue = Double.parseDouble(v.replace(',', '.')); }
        void setBoolean(String v) { boolValue = v.trim().matches("1|ON|on|true"); }
        double asDouble()         { return doubleValue; }
        boolean getBoolean()      { return boolValue; }
        String asString()         { return "bool".equals(type) ? String.valueOf(boolValue) : String.valueOf(doubleValue); }
    }

    public String getName() {
        return name;
    }
}