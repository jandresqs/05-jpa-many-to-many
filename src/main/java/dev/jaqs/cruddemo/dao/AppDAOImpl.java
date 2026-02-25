package dev.jaqs.cruddemo.dao;

import dev.jaqs.cruddemo.entity.Course;
import dev.jaqs.cruddemo.entity.Instructor;
import dev.jaqs.cruddemo.entity.InstructorDetail;
import dev.jaqs.cruddemo.entity.Student;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public class AppDAOImpl implements AppDAO{

    private final EntityManager entityManager;

    @Autowired
    public AppDAOImpl(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public Instructor findInstructorById(Long id) {
        return entityManager.find(Instructor.class, id);
    }

    @Override
    @Transactional // Better in the service layer
    public void saveInstructor(Instructor instructor) {
        entityManager.persist(instructor);
    }

    @Override
    @Transactional
    public void deleteInstructorById(Long id) {
        Instructor instructor = findInstructorById(id);
        List<Course> courses = instructor.getCourses();
        // Break association for all courses
        for (Course course : courses) {
            course.setInstructor(null);
        }
        entityManager.remove(instructor);
    }

    @Override
    public InstructorDetail findInstructorDetailById(Long id) {
        return entityManager.find(InstructorDetail.class, id);
    }

    @Override
    @Transactional
    public void deleteInstructorDetailById(Long id) {
        InstructorDetail instructorDetail = findInstructorDetailById(id);

        // To remove the associated object reference
        // to break bi-directional link
        // instructorDetail.setInstructor(null);

        entityManager.remove(instructorDetail);
    }

    @Override
    public List<Course> findCoursesByInstructorId(Long id) {
        TypedQuery<Course> query = entityManager.createQuery(
                "from Course where instructor.id = :data", Course.class);
        query.setParameter("data", id);
        return query.getResultList();
    }

    @Override
    public Instructor findInstructorByIdJoinFetch(Long id) {
        TypedQuery<Instructor> query =
                entityManager.createQuery(
                        "select i from Instructor i " +
                        "join fetch i.instructorDetail " +
                        "join fetch i.courses " +
                                "where i.id = :data"
                        , Instructor.class);
        query.setParameter("data", id);
        return query.getSingleResult();
    }

    @Override
    @Transactional
    public void UpdateInstructor(Instructor instructor) {
        entityManager.merge(instructor);
    }

    @Override
    public Course findCourseById(Long id) {
        return entityManager.find(Course.class, id);
    }

    @Override
    @Transactional
    public void UpdateCourse(Course course) {
        entityManager.merge(course);
    }

    @Override
    @Transactional
    public void deleteCourseById(Long id) {
        Course course = findCourseById(id);
        entityManager.remove(course);
    }

    @Override
    @Transactional
    public void saveCourse(Course course) {
        entityManager.persist(course);
    }

    @Override
    public Course findCourseAndReviewsById(Long id) {
        TypedQuery<Course> query = entityManager.createQuery(
                "select c from Course c " +
                "join fetch c.reviews " +
                "where c.id = :data",
                Course.class);
        query.setParameter("data", id);
        return query.getSingleResult();
    }

    @Override
    public Course findCourseAndStudentsByCourseId(Long id) {
        TypedQuery<Course> query = entityManager.createQuery(
                "select c from Course c " +
                "join fetch c.students " +
                "where c.id = :data",
                Course.class
        );
        query.setParameter("data", id);
        return query.getSingleResult();
    }

    @Override
    public Student findStudentAndCoursesByStudentId(Long id) {
        TypedQuery<Student> query = entityManager.createQuery(
                "select s from Student s " +
                "join fetch s.courses " +
                "where s.id = :data",
                Student.class
        );
        query.setParameter("data", id);
        return query.getSingleResult();
    }

    @Override
    @Transactional
    public void update(Student student) {
        entityManager.merge(student);
    }

    @Override
    @Transactional
    public void deleteStudentById(Long id) {
        Student student = entityManager.find(Student.class, id);
        List<Course> courses = student.getCourses();
        // break the association of all courses for the student
        for (Course course : courses) {
            course.getStudents().remove(student);
        }
        entityManager.remove(student);
    }

}
