package com.lld.courseregistrationsystem.entities;

import com.lld.courseregistrationsystem.enums.RegistrationEvent;
import com.lld.courseregistrationsystem.observer.RegistrationObserver;
import com.lld.courseregistrationsystem.search.CourseSearchService;
import com.lld.courseregistrationsystem.search.SearchCriteria;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

// Facade -- single entry point for all registration operations.
// Manages students, courses, registrations, search, and observer notifications.
public class CourseRegistrationSystem {
    private final Map<String, Student> students = new ConcurrentHashMap<>();
    private final Map<String, Course> courses = new ConcurrentHashMap<>();
    private final List<Registration> registrationHistory = new CopyOnWriteArrayList<>();
    private final List<RegistrationObserver> observers = new CopyOnWriteArrayList<>();
    private final CourseSearchService searchService = new CourseSearchService();

    // -- Students --

    public Student registerStudent(String id, String name, String email) {
        Student student = new Student(id, name, email);
        students.put(id, student);
        return student;
    }

    public Student getStudent(String id) {
        return students.get(id);
    }

    // -- Courses --

    public Course addCourse(String code, String name, String instructor, int maxCapacity) {
        Course course = new Course(code, name, instructor, maxCapacity);
        courses.put(code, course);
        return course;
    }

    public Course getCourse(String code) {
        return courses.get(code);
    }

    // -- Registration --

    // Register a student for a course.
    // CAS on Course.tryEnroll() ensures only one thread wins the last seat.
    // Student's registeredCourses Set prevents duplicate registration.
    public Registration register(String studentId, String courseCode) {
        Student student = students.get(studentId);
        Course course = courses.get(courseCode);
        if (student == null) throw new RuntimeException("Student not found: " + studentId);
        if (course == null) throw new RuntimeException("Course not found: " + courseCode);

        // Idempotent check: already registered?
        if (student.isRegisteredFor(courseCode)) {
            throw new RuntimeException(student.getName() + " is already registered for " + courseCode);
        }

        // CAS: try to claim a seat. Only one thread wins the last seat.
        if (!course.tryEnroll()) {
            notifyObservers(RegistrationEvent.COURSE_FULL, student.getName(), courseCode,
                    "Course is full (" + course.getMaxCapacity() + "/" + course.getMaxCapacity() + ")");
            throw new RuntimeException("Course " + courseCode + " is full");
        }

        // Seat claimed -- add to student's registered set
        student.addCourse(courseCode);

        // Create registration record
        Registration reg = new Registration(studentId, courseCode);
        registrationHistory.add(reg);

        notifyObservers(RegistrationEvent.REGISTERED, student.getName(), courseCode,
                "Enrolled successfully (" + course.getEnrolledCount() + "/" + course.getMaxCapacity() + ")");
        return reg;
    }

    // Drop a student from a course. Frees one seat.
    public void drop(String studentId, String courseCode) {
        Student student = students.get(studentId);
        Course course = courses.get(courseCode);
        if (student == null) throw new RuntimeException("Student not found: " + studentId);
        if (course == null) throw new RuntimeException("Course not found: " + courseCode);

        if (!student.isRegisteredFor(courseCode)) {
            throw new RuntimeException(student.getName() + " is not registered for " + courseCode);
        }

        // Remove from student's set + release seat atomically
        student.removeCourse(courseCode);
        course.dropEnrollment();

        notifyObservers(RegistrationEvent.DROPPED, student.getName(), courseCode,
                "Dropped (" + course.getEnrolledCount() + "/" + course.getMaxCapacity() + ")");
    }

    // -- Search --

    public List<Course> searchCourses(SearchCriteria criteria) {
        return searchService.search(courses.values(), criteria);
    }

    // -- View student's courses --

    public List<Course> getStudentCourses(String studentId) {
        Student student = students.get(studentId);
        if (student == null) throw new RuntimeException("Student not found: " + studentId);
        return student.getRegisteredCourses().stream()
                .map(courses::get)
                .collect(Collectors.toList());
    }

    // -- Registration history --

    public List<Registration> getRegistrationHistory() {
        return List.copyOf(registrationHistory);
    }

    // -- Observer --

    public void subscribe(RegistrationObserver observer) { observers.add(observer); }
    public void unsubscribe(RegistrationObserver observer) { observers.remove(observer); }

    private void notifyObservers(RegistrationEvent event, String studentName,
                                  String courseCode, String message) {
        for (RegistrationObserver obs : observers) {
            obs.onEvent(event, studentName, courseCode, message);
        }
    }
}
