package org.example.scpi;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;

public class SCPIdevice {
    private final String name;
    private final Map<String, StateVariable> state = new LinkedHashMap<>();

    public SCPIdevice(String resourcePath) {
        InputStream in = SCPIdevice.class.getResourceAsStream(resourcePath);
        if (in == null) {
            throw new IllegalArgumentException("Нет файла в classpath: " + resourcePath);
        }
        try {
            Document doc = DocumentBuilderFactory.newInstance()
                    .newDocumentBuilder().parse(in);
            Element root = doc.getDocumentElement();
            this.name = root.getAttribute("name");
            loadState(root);
        } catch (Exception e) {
            throw new IllegalArgumentException("Не удалось разобрать XML: " + e.getMessage(), e);
        }
    }

    private void loadState(Element root) {
        NodeList vars = root.getElementsByTagName("variable");
        for (int i = 0; i < vars.getLength(); i++) {
            Element e = (Element) vars.item(i);
            state.put(e.getAttribute("name"),
                    new StateVariable(e.getAttribute("type"), e.getAttribute("value")));
        }
    }

    public String getName() {
        return name;
    }

    private static class StateVariable {
        private final String type;
        private double doubleValue;
        private boolean boolValue;
        private String stringValue;

        StateVariable(String type, String value) {
            this.type = type;
            if (value != null) {
                set(value);
            }
        }

        /** Разбор строки из XML или из команды INP/CURR — по типу. */
        void set(String value) {
            switch (type) {
                case "bool"   -> boolValue   = value.matches("1|ON|on|true|TRUE");
                case "double" -> doubleValue = Double.parseDouble(value.replace(',', '.'));
                case "string" -> stringValue = value;
                default -> throw new IllegalArgumentException("Неизвестный тип: " + type);
            }
        }

        /** Вывод для ответов на запросы (?). */
        String get() {
            return switch (type) {
                case "bool"   -> String.valueOf(boolValue);
                case "double" -> String.valueOf(doubleValue);
                case "string" -> stringValue;
                default -> throw new IllegalStateException("Неизвестный тип: " + type);
            };
        }
    }

}