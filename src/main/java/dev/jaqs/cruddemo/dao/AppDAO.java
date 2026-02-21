package dev.jaqs.cruddemo.dao;

import dev.jaqs.cruddemo.entity.Instructor;
import dev.jaqs.cruddemo.entity.InstructorDetail;

public interface AppDAO {

    // Instructor

    Instructor findInstructorById(Long id);

    void saveInstructor(Instructor instructor);

    void deleteInstructorById(Long id);

    // Instructor Detail

    InstructorDetail findInstructorDetailById(Long id);

    void deleteInstructorDetailById(Long id);
}
