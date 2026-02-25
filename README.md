# 🔗 Many-to-Many Mapping with JPA/Hibernate in Spring Boot

![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.1.5-brightgreen?style=flat&logo=spring) ![JPA](https://img.shields.io/badge/JPA-Jakarta%20Persistence-blue) ![Hibernate](https://img.shields.io/badge/Hibernate-6.2-orange) ![MySQL](https://img.shields.io/badge/MySQL-8.0-blue?logo=mysql) ![Maven](https://img.shields.io/badge/Maven-3.9-red?logo=apache-maven)

This project extends the previous mappings by adding a **many-to-many relationship** between `Course` and `Student`. A course can have many students, and a student can enroll in many courses. This is implemented using a **join table** and a **bidirectional relationship** with proper cascade and fetch strategies.

---

## 📋 Table of Contents

- [Technologies Used](#technologies-used)
- [Project Structure](#project-structure)
- [Database Schema](#database-schema)
- [Key Concepts](#key-concepts)
    - [@ManyToMany and @JoinTable](#manytomany-and-jointable)
    - [Owning Side vs Inverse Side](#owning-side-vs-inverse-side)
    - [Cascade Types](#cascade-types)
    - [Fetch Types: LAZY](#fetch-types-lazy)
    - [Handling LazyInitializationException](#handling-lazyinitializationexception)
    - [Convenience Methods for Bidirectional Sync](#convenience-methods-for-bidirectional-sync)
- [Code Walkthrough](#code-walkthrough)
    - [Entities](#entities)
    - [DAO Layer](#dao-layer)
    - [Application Runner](#application-runner)
- [How to Run](#how-to-run)
- [Conclusion](#conclusion)

---

## 🛠️ Technologies Used

| Technology       | Description                                 | Icon |
|------------------|---------------------------------------------|------|
| **Spring Boot**  | Framework for rapid development             | 🌱 |
| **Spring Data JPA** | Abstraction over JPA                       | 📦 |
| **Hibernate**    | JPA implementation (ORM)                    | 🏢 |
| **MySQL**        | Relational database                         | 🐬 |
| **Maven**        | Build and dependency management             | 📦 |
| **Java 21**      | Programming language                        | ☕ |

---

## 📁 Project Structure

```
01-jpa-one-to-one-uni/
├── pom.xml
├── src/main/java/dev/jaqs/cruddemo/
│   ├── CruddemoApplication.java          # Main class
│   ├── dao/
│   │   ├── AppDAO.java                    # DAO interface
│   │   └── AppDAOImpl.java                 # DAO implementation
│   └── entity/
│       ├── Instructor.java                  # Instructor entity
│       ├── InstructorDetail.java            # InstructorDetail entity
│       ├── Course.java                      # Course entity
│       ├── Review.java                      # Review entity
│       └── Student.java                     # Student entity (new)
└── src/main/resources/
    └── application.properties               # DB & logging config
```

---

## 🗄️ Database Schema

The many-to-many relationship between `course` and `student` is managed through a join table `course_student`.

```mermaid
erDiagram
    INSTRUCTOR ||--o| INSTRUCTOR_DETAIL : has
    INSTRUCTOR ||--o{ COURSE : teaches
    COURSE ||--o{ REVIEW : has
    COURSE }o--o{ STUDENT : via
    COURSE_STUDENT {
        bigint course_id FK
        bigint student_id FK
    }
    INSTRUCTOR {
        bigint id PK
        varchar first_name
        varchar last_name
        varchar email
        bigint instructor_detail_id FK
    }
    INSTRUCTOR_DETAIL {
        bigint id PK
        varchar youtube_channel
        varchar hobby
    }
    COURSE {
        bigint id PK
        varchar title
        bigint instructor_id FK
    }
    REVIEW {
        bigint id PK
        varchar comment
        bigint course_id FK
    }
    STUDENT {
        bigint id PK
        varchar first_name
        varchar last_name
        varchar email
    }
```

- **`course_student`** – join table with two foreign keys: `course_id` (references `course.id`) and `student_id` (references `student.id`). The composite primary key is typically both columns.
- This table allows a many-to-many relationship without modifying the `course` or `student` tables.

---

## 🔑 Key Concepts

### 🧩 @ManyToMany and @JoinTable

The `@ManyToMany` annotation is used to define a many-to-many association. Because a relational database cannot directly represent a many-to-many relationship, we use a **join table**.

#### On the Owning Side (`Course`)
```java
@ManyToMany(fetch = FetchType.LAZY,
            cascade = {CascadeType.PERSIST, CascadeType.MERGE,
                       CascadeType.REFRESH, CascadeType.DETACH})
@JoinTable(name = "course_student",
           joinColumns = @JoinColumn(name = "course_id"),
           inverseJoinColumns = @JoinColumn(name = "student_id"))
private List<Student> students;
```

- **`@JoinTable`** specifies the join table details:
    - `name` – the name of the join table (`course_student`).
    - `joinColumns` – the foreign key column(s) referencing the owning entity (`course_id`).
    - `inverseJoinColumns` – the foreign key column(s) referencing the inverse entity (`student_id`).

#### On the Inverse Side (`Student`)
```java
@ManyToMany(fetch = FetchType.LAZY,
            cascade = {CascadeType.PERSIST, CascadeType.MERGE,
                       CascadeType.REFRESH, CascadeType.DETACH},
            mappedBy = "students")
private List<Course> courses;
```

- **`mappedBy = "students"`** indicates that the `students` field in the `Course` entity owns the relationship. The inverse side does **not** manage the join table; it's just a mirror.

### 🎯 Owning Side vs Inverse Side

| Side        | Entity    | Role                                    | Annotation              |
|-------------|-----------|-----------------------------------------|-------------------------|
| **Owning**  | `Course`  | Manages the join table relationship.    | `@JoinTable`            |
| **Inverse** | `Student` | Mirrors the owning side using `mappedBy`. | `mappedBy = "students"` |

The owning side is responsible for persisting/updating the relationship in the join table. Changes to the collection on the owning side (adding/removing students) will be reflected in the database.

### 💥 Cascade Types

We carefully selected cascade types for both sides:

```java
cascade = {CascadeType.PERSIST, CascadeType.MERGE,
           CascadeType.REFRESH, CascadeType.DETACH}
```

- **`PERSIST`** – when saving a course, also save any new students added to its collection.
- **`MERGE`** – when updating a course, merge changes to its students.
- **`REFRESH`** – refresh students when refreshing a course.
- **`DETACH`** – detach students when detaching a course.
- **`REMOVE`** is **excluded** because we do not want to delete a student when a course is deleted, nor delete a course when a student is deleted. The relationship should be independent.

### ⚡ Fetch Types: LAZY

The default fetch type for `@ManyToMany` is `LAZY`. This means the collection of students (or courses) is loaded only when accessed, saving memory and improving performance.

```java
@ManyToMany(fetch = FetchType.LAZY, ...)
```

However, accessing a lazy collection outside a persistence context (after the transaction ends) leads to `LazyInitializationException`. We address this with dedicated query methods using `JOIN FETCH`.

### 🚫 Handling LazyInitializationException

We provide two DAO methods that use **`JOIN FETCH`** to load the associated collections eagerly:

```java
// Load a course with its students
public Course findCourseAndStudentsByCourseId(Long id) {
    TypedQuery<Course> query = entityManager.createQuery(
            "select c from Course c join fetch c.students where c.id = :data",
            Course.class);
    query.setParameter("data", id);
    return query.getSingleResult();
}

// Load a student with its courses
public Student findStudentAndCoursesByStudentId(Long id) {
    TypedQuery<Student> query = entityManager.createQuery(
            "select s from Student s join fetch s.courses where s.id = :data",
            Student.class);
    query.setParameter("data", id);
    return query.getSingleResult();
}
```

`JOIN FETCH` forces Hibernate to retrieve the associated entities in the same SQL query (using an outer join), so they are available even after the transaction commits.

### 🤝 Convenience Methods for Bidirectional Sync

To keep both sides of the relationship consistent, we add convenience methods:

#### In `Course.java`
```java
public void addStudent(Student student) {
    if (students == null) students = new ArrayList<>();
    students.add(student);
}
```

#### In `Student.java`
```java
public void addCourse(Course course) {
    if (courses == null) courses = new ArrayList<>();
    courses.add(course);
    course.addStudent(this);   // synchronize the other side
}
```

The `addCourse` method in `Student` not only adds the course to the student's list but also adds the student to the course's list. This ensures the in‑memory representation stays in sync and avoids issues when persisting.

---

## 🔍 Code Walkthrough

### 1️⃣ Entities

#### `Course.java` (Owning Side)
```java
@Entity
@Table(name = "course")
public class Course {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String title;

    @ManyToOne(...) // instructor relationship (existing)
    private Instructor instructor;

    @OneToMany(...) // reviews relationship (existing)
    private List<Review> reviews;

    @ManyToMany(fetch = FetchType.LAZY,
                cascade = {CascadeType.PERSIST, CascadeType.MERGE,
                           CascadeType.REFRESH, CascadeType.DETACH})
    @JoinTable(name = "course_student",
               joinColumns = @JoinColumn(name = "course_id"),
               inverseJoinColumns = @JoinColumn(name = "student_id"))
    private List<Student> students;

    // constructors, getters, setters

    public void addStudent(Student student) {
        if (students == null) students = new ArrayList<>();
        students.add(student);
    }
}
```

#### `Student.java` (Inverse Side)
```java
@Entity
@Table(name = "student")
public class Student {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "first_name")
    private String firstName;
    @Column(name = "last_name")
    private String lastName;
    private String email;

    @ManyToMany(fetch = FetchType.LAZY,
                cascade = {CascadeType.PERSIST, CascadeType.MERGE,
                           CascadeType.REFRESH, CascadeType.DETACH},
                mappedBy = "students")
    private List<Course> courses;

    // constructors, getters, setters

    public void addCourse(Course course) {
        if (courses == null) courses = new ArrayList<>();
        courses.add(course);
        course.addStudent(this);   // synchronize both sides
    }
}
```

### 2️⃣ DAO Layer

#### `AppDAO.java` – Interface additions
```java
public interface AppDAO {
    // ... existing methods ...
    Course findCourseAndStudentsByCourseId(Long id);
    Student findStudentAndCoursesByStudentId(Long id);
    void update(Student student);
    void deleteStudentById(Long id);
}
```

#### `AppDAOImpl.java` – Implementations
```java
@Override
public Course findCourseAndStudentsByCourseId(Long id) {
    TypedQuery<Course> query = entityManager.createQuery(
            "select c from Course c join fetch c.students where c.id = :data",
            Course.class);
    query.setParameter("data", id);
    return query.getSingleResult();
}

@Override
public Student findStudentAndCoursesByStudentId(Long id) {
    TypedQuery<Student> query = entityManager.createQuery(
            "select s from Student s join fetch s.courses where s.id = :data",
            Student.class);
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

    // Break the association on the other side before deletion
    for (Course course : courses) {
        course.getStudents().remove(student);
    }

    entityManager.remove(student);
}
```

- **`update`** – used to persist changes after adding new courses to a student.
- **`deleteStudentById`** – before removing a student, we iterate through its courses and remove the student from each course's students collection. This breaks the link in the join table and avoids foreign key constraint violations.

### 3️⃣ Application Runner

`CruddemoApplication` contains several demo methods for the many-to-many relationship:

#### `createCourseAndStudents`
```java
private void createCourseAndStudents(AppDAO appDAO) {
    Course course = new Course("Pacman - How to score one million points");
    Student student1 = new Student("John", "Doe", "johndoe@luv2code.com");
    Student student2 = new Student("Jane", "Doe", "janedoe@luv2code.com");

    course.addStudent(student1);   // add students to course
    course.addStudent(student2);

    System.out.println("Saving course: " + course);
    System.out.println("Saving associated students: " + course.getStudents());

    appDAO.saveCourse(course);     // cascade saves students as well

    System.out.println("Done!");
}
```

#### `retrieveCourseAndStudents`
```java
public void retrieveCourseAndStudents(AppDAO appDAO) {
    Course course = appDAO.findCourseAndStudentsByCourseId(10L);
    System.out.println("Retrieving course and students");
    System.out.println(course);
    System.out.println(course.getStudents()); // loaded via JOIN FETCH
    System.out.println("Done!");
}
```

#### `retrieveStudentAndCourses`
```java
public void retrieveStudentAndCourses(AppDAO appDAO) {
    Student student = appDAO.findStudentAndCoursesByStudentId(1L);
    System.out.println("Retrieving student and courses");
    System.out.println(student);
    System.out.println(student.getCourses()); // loaded via JOIN FETCH
    System.out.println("Done!");
}
```

#### `addMoreCoursesToStudent`
```java
public void addMoreCoursesToStudent(AppDAO appDAO) {
    Long id = 1L;
    Student student = appDAO.findStudentAndCoursesByStudentId(id);
    System.out.println("Adding more courses to student: " + student);
    Course course1 = new Course("Air Guitar - The Ultimate Guide");
    Course course2 = new Course("Air Guitar - The Ultimate Guide 2");
    student.addCourse(course1);   // convenience method syncs both sides
    student.addCourse(course2);
    appDAO.update(student);        // merge the student (cascade saves courses)
    System.out.println("Done!");
}
```

#### `deleteStudent`
```java
public void deleteStudent(AppDAO appDAO) {
    Long id = 1L;
    System.out.println("Deleting student with id: " + id);
    appDAO.deleteStudentById(id);
    System.out.println("Done!");
}
```

---

## 🚀 How to Run

### Prerequisites

- JDK 21 or later
- MySQL Server running locally
- Maven 3.9+

### Steps

1. **Create the database** in MySQL:
   ```sql
   CREATE DATABASE hb-05-many-to-many;
   ```
2. **Update database credentials** in `application.properties`:
   ```properties
   spring.datasource.url=jdbc:mysql://localhost:3306/hb-05-many-to-many
   spring.datasource.username=springstudent
   spring.datasource.password=springstudent
   ```
3. **Build and run**:
   ```bash
   mvn clean install
   mvn spring-boot:run
   ```
4. **Uncomment the desired method** in `commandLineRunner` to test:
    - `createCourseAndStudents` – creates a course with two students.
    - `retrieveCourseAndStudents` – fetches a course with its students using `JOIN FETCH`.
    - `retrieveStudentAndCourses` – fetches a student with their courses using `JOIN FETCH`.
    - `addMoreCoursesToStudent` – adds two new courses to an existing student.
    - `deleteStudent` – deletes a student after breaking associations.

### Sample Console Output (Create)

```
Saving course: Course{id=null, title='Pacman - How to score one million points'}
Saving associated students: [Student{id=null, firstName='John', lastName='Doe', email='johndoe@luv2code.com'}, Student{id=null, firstName='Jane', lastName='Doe', email='janedoe@luv2code.com'}]
Hibernate: insert into student (email, first_name, last_name) values (?, ?, ?)
Hibernate: insert into student (email, first_name, last_name) values (?, ?, ?)
Hibernate: insert into course (title, instructor_id) values (?, ?)
Hibernate: insert into course_student (course_id, student_id) values (?, ?)
Hibernate: insert into course_student (course_id, student_id) values (?, ?)
Done!
```

---

## ✅ Conclusion

This project now demonstrates a complete **many-to-many bidirectional mapping** between `Course` and `Student`. Key takeaways:

- Use `@ManyToMany` with `@JoinTable` to define the relationship and specify the join table columns.
- Designate an **owning side** (typically the entity that you will modify more often) and use `mappedBy` on the inverse side.
- Choose **cascade types** carefully; exclude `REMOVE` to avoid unintended deletions.
- Prefer **LAZY fetching** for collections to optimize performance, but use **`JOIN FETCH`** in queries when you need to load associated data eagerly.
- Implement **convenience methods** to keep both sides of a bidirectional relationship in sync.
- When deleting an entity in a many-to-many relationship, **break the associations** on the other side first to maintain referential integrity.

Feel free to uncomment the demo methods in `CommandLineRunner` to explore each scenario. Extend the project by adding more complex queries, services, or a web layer.

---

📌 **Note**: For production applications, move `@Transactional` to a service layer and add proper exception handling. The logging level is set to `warn` for the root logger to reduce noise, but SQL binding is shown for learning purposes.

**Happy Coding!** 🎉