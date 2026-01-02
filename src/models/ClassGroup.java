package models;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class ClassGroup {
    private String classId;
    private String className;
    private String teacherId;
    private List<String> studentIds;

    public ClassGroup() {}

    public ClassGroup(String classId, String className, String teacherId, List<String> studentIds) {
        this.classId = classId;
        this.className = className;
        this.teacherId = teacherId;
        this.studentIds = studentIds;
    }

    public static ClassGroup fromString(String line) {
        String[] t = line.split("\\|", -1);
        ClassGroup c = new ClassGroup();
        c.setClassId(val(t, 0));
        c.setClassName(val(t, 1));
        c.setTeacherId(val(t, 2));
        String students = val(t, 3);
        List<String> ids = new ArrayList<>();
        if (!students.isEmpty()) ids = Arrays.stream(students.split(","))
                .map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toList());
        c.setStudentIds(ids);
        return c;
    }

    public String toFileString() {
        String students = studentIds == null ? "" : String.join(",", studentIds);
        return join(classId, className, teacherId, students);
    }

    @Override
    public String toString() { return "ClassGroup{" + toFileString() + "}"; }

    private static String val(String[] arr, int idx) { return idx < arr.length ? arr[idx].trim() : ""; }
    private static String join(String... parts) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) { if (i > 0) sb.append('|'); sb.append(parts[i] == null ? "" : parts[i].trim()); }
        return sb.toString();
    }

    public String getClassId() { return classId; }
    public void setClassId(String classId) { this.classId = classId; }
    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }
    public String getTeacherId() { return teacherId; }
    public void setTeacherId(String teacherId) { this.teacherId = teacherId; }
    public List<String> getStudentIds() { return studentIds; }
    public void setStudentIds(List<String> studentIds) { this.studentIds = studentIds; }
}


