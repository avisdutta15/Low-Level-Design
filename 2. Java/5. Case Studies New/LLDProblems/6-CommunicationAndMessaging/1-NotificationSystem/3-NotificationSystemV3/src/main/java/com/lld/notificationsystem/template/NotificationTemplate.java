package com.lld.notificationsystem.template;

import java.util.Map;

public class NotificationTemplate {
    private final String name;
    private final String templateString;

    public NotificationTemplate(String name, String templateString) {
        this.name = name;
        this.templateString = templateString;
    }

    public String getName() { return name; }
    public String getTemplateString() { return templateString; }

    // Replaces {{key}} placeholders with values from context
    public String render(Map<String, String> context) {
        String result = templateString;
        for (Map.Entry<String, String> entry : context.entrySet()) {
            result = result.replace("{{" + entry.getKey() + "}}", entry.getValue());
        }
        return result;
    }
}
