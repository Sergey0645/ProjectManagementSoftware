// Незмінний об'єкт статусу завдання, який містить його код та назву.
package com.projectmanagement.flyweight;

// Спільний незмінний об'єкт статусу завдання
public final class TaskStatus {

    private final String code;
    private final String title;

    TaskStatus(String code, String title) {

        this.code = code;
        this.title = title;
    }

    public String code() {

        return code;
    }

    public String title() {

        return title;
    }
}