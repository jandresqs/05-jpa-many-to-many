package dev.jaqs.cruddemo.dao;

import dev.jaqs.cruddemo.entity.Course;
import dev.jaqs.cruddemo.entity.Instructor;
import dev.jaqs.cruddemo.entity.InstructorDetail;

import java.util.List;

public interface AppDAO {

    // Instructor

    Instructor findInstructorById(Long id);

    void saveInstructor(Instructor instructor);

    void deleteInstructorById(Long id);

    // Instructor Detail

    InstructorDetail findInstructorDetailById(Long id);

    void deleteInstructorDetailById(Long id);

    // Courses

    List<Course> findCoursesByInstructorId(Long id);

    // Instructor with courses

    Instructor findInstructorByIdJoinFetch(Long id);

    void UpdateInstructor(Instructor instructor);

    // Course

    Course findCourseById(Long id);

    void UpdateCourse(Course course);

    void deleteCourseById(Long id);

    void saveCourse(Course course);

    Course findCourseAndReviewsById(Long id);
}
