package dev.jaqs.cruddemo;

import dev.jaqs.cruddemo.dao.AppDAO;
import dev.jaqs.cruddemo.dao.AppDAOImpl;
import dev.jaqs.cruddemo.entity.Course;
import dev.jaqs.cruddemo.entity.Instructor;
import dev.jaqs.cruddemo.entity.InstructorDetail;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.util.List;

@SpringBootApplication
public class CruddemoApplication {

	public static void main(String[] args) {
		SpringApplication.run(CruddemoApplication.class, args);
	}

	@Bean
	public CommandLineRunner commandLineRunner(AppDAO appDAO, AppDAOImpl appDAOImpl) {
		return runner -> {

			// Commented methods so that they can be invoked one by one

			//createInstructor(appDAO);
			//findInstructor(appDAO);
			//deleteInstructor(appDAO);
			//findInstructorDetail(appDAO);
			//deleteInstructorDetail(appDAO);

			//createInstructorWithCourses(appDAO);
			//findInstructorWithCourses(appDAO);
			//findCoursesForInstructor(appDAO);
			//findInstructorWithCoursesJoinFetch(appDAO);
			//updateInstructor(appDAO);
			//updateCourse(appDAO);
			//deleteCourse(appDAO);
		};
	}

	private void createInstructor(AppDAO appDAO) {
		Instructor instructor = new Instructor(
				"Angel",
				"Roa",
				"angel@luv2code.com");

		InstructorDetail instructorDetail = new InstructorDetail("http://angelroa.com/youtube", "Reading");
/*

		Instructor instructor = new Instructor(
				"John",
				"Doe",
				"johndoe@luv2code.com");

		InstructorDetail instructorDetail = new InstructorDetail("http://johndoe.com/youtube", "Searching");
*/

		instructor.setInstructorDetail(instructorDetail); // Associate the independent objects

		System.out.println("Saving instructor: " + instructor);
		appDAO.saveInstructor(instructor); // this will ALSO save the details object
		System.out.println("Done!");
	}

	private void findInstructor(AppDAO appDAO) {
		Long id= 2L;
		System.out.println("Finding instructor with id: " + id);
		Instructor instructor = appDAO.findInstructorById(id);
		System.out.println(instructor);
		System.out.println(instructor.getInstructorDetail());
	}

	private void deleteInstructor(AppDAO appDAO) {
		Long id= 2L;
		System.out.println("Deleting instructor with id: " + id);
		appDAO.deleteInstructorById(id);
		System.out.println("Done!");
	}

	private void findInstructorDetail(AppDAO appDAO) {
		Long id= 1L;
		System.out.println("Finding instructor detail with id: " + id);
		InstructorDetail instructorDetail = appDAO.findInstructorDetailById(id);
		System.out.println(instructorDetail);
	}

	private void deleteInstructorDetail(AppDAO appDAO) {
		Long id= 3L;
		System.out.println("Deleting instructor detail with id: " + id);
		appDAO.deleteInstructorDetailById(id);
	}

	public void createInstructorWithCourses(AppDAO appDAO) {

		Instructor instructor = new Instructor(
				"Judith",
				"Sanabria",
				"judith@luv2code.com");

		InstructorDetail instructorDetail = new InstructorDetail("http://jsf.com/youtube", "Teaching");
		instructor.setInstructorDetail(instructorDetail); // Associate the independent objects

		Course course01 = new Course("Spanish");
		Course course02 = new Course("English");

		instructor.addCourse(course01);
		instructor.addCourse(course02);

		System.out.println("Saving instructor: " + instructor);
		System.out.println("The courses: " + instructor.getCourses());
		appDAO.saveInstructor(instructor); // this will ALSO save the details object // This will ALSO save the courses
		System.out.println("Done!");
	}

	public void findInstructorWithCourses(AppDAO appDAO) {
		Long id= 2L;
		System.out.println("Finding instructor with id: " + id);
		Instructor instructor = appDAO.findInstructorById(id);
		System.out.println(instructor);
		System.out.println(instructor.getCourses());
	}

	public void findCoursesForInstructor(AppDAO appDAO) {
		Long id= 2L;
		System.out.println("Finding instructor with id: " + id);
		Instructor instructor = appDAO.findInstructorById(id);
		System.out.println(instructor);
		System.out.println("Finding courses for instructor with id: " + id);
		List<Course> courses = appDAO.findCoursesByInstructorId(id);
		System.out.println(courses);
		System.out.println("Done!");
	}

	public void findInstructorWithCoursesJoinFetch(AppDAO appDAO) {
		System.out.println("Finding instructor with id: " + 2L);
		Instructor instructor = appDAO.findInstructorByIdJoinFetch(2L);
		System.out.println("Instructor: ");
		System.out.println(instructor);
		System.out.println("Associated courses: ");
		System.out.println(instructor.getCourses());
	}

	public void updateInstructor(AppDAO appDAO) {
		Instructor instructor = appDAO.findInstructorById(2L);
		System.out.println("Updating instructor: " + instructor);
		instructor.setLastName("Roa-Updated");
		appDAO.UpdateInstructor(instructor);
		System.out.println("New instructor: " + instructor);
	}

	public void updateCourse(AppDAO appDAO) {
		Course course = appDAO.findCourseById(10L);
		System.out.println("Updating course: " + course);
		course.setTitle("Air Guitar - The Ultimate Guide Updated");
		appDAO.UpdateCourse(course);
		System.out.println("New course: " + course);
	}

	public void deleteCourse(AppDAO appDAO) {
		Long id= 10L;
		System.out.println("Deleting course with id: " + id);
		appDAO.deleteCourseById(id);
		System.out.println("Done!");
	}

}
