# 🔗 One-to-Many / Many-to-One Mapping with JPA/Hibernate in Spring Boot

![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.1.5-brightgreen?style=flat&logo=spring) ![JPA](https://img.shields.io/badge/JPA-Jakarta%20Persistence-blue) ![Hibernate](https://img.shields.io/badge/Hibernate-6.2-orange) ![MySQL](https://img.shields.io/badge/MySQL-8.0-blue?logo=mysql) ![Maven](https://img.shields.io/badge/Maven-3.9-red?logo=apache-maven)

This project extends the bidirectional one-to-one mapping by adding a **one-to-many (and many-to-one) relationship** between `Instructor` and `Course` entities. An instructor can teach many courses, while each course belongs to a single instructor. This demonstrates how to properly map such relationships, handle cascading operations, manage fetch strategies, and avoid common pitfalls like `LazyInitializationException`.

---

## 📋 Table of Contents

- [Technologies Used](#technologies-used)
- [Project Structure](#project-structure)
- [Database Schema](#database-schema)
- [Key Concepts](#key-concepts)
    - [@OneToMany and @ManyToOne](#onetoMany-and-manytoone)
    - [Owning Side vs Inverse Side](#owning-side-vs-inverse-side)
    - [Cascade Types](#cascade-types)
    - [Fetch Types: LAZY vs EAGER](#fetch-types-lazy-vs-eager)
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
│       ├── Instructor.java                  # Instructor entity (one side)
│       ├── InstructorDetail.java            # InstructorDetail entity
│       └── Course.java                      # Course entity (many side)
└── src/main/resources/
    └── application.properties               # DB & logging config
```

---

## 🗄️ Database Schema

The database now includes three tables: `instructor`, `instructor_detail`, and `course`.

```mermaid
erDiagram
    INSTRUCTOR ||--o| INSTRUCTOR_DETAIL : has
    INSTRUCTOR ||--o{ COURSE : teaches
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
```

- **`instructor`** – primary table, contains a foreign key to `instructor_detail`.
- **`instructor_detail`** – detail information for an instructor.
- **`course`** – contains a foreign key `instructor_id` referencing `instructor(id)`. This makes `course` the **owning side** of the relationship with `instructor`.

---

## 🔑 Key Concepts

### 🔄 @OneToMany and @ManyToOne

These two annotations work together to define a bidirectional one-to-many relationship.

#### On the "One" Side (`Instructor`)
```java
@OneToMany(mappedBy = "instructor",
           fetch = FetchType.LAZY,
           cascade = {CascadeType.PERSIST, CascadeType.MERGE,
                      CascadeType.REFRESH, CascadeType.DETACH})
private List<Course> courses;
```

- **`mappedBy = "instructor"`** indicates that the `instructor` field in the `Course` entity owns the relationship (i.e., it holds the foreign key).
- **`fetch = FetchType.LAZY`** means the collection of courses will be loaded only when accessed (recommended for performance).
- **`cascade`** defines which operations are propagated from `Instructor` to its `Course` entities. Here we exclude `REMOVE` to avoid deleting courses when an instructor is deleted.

#### On the "Many" Side (`Course`)
```java
@ManyToOne(cascade = {CascadeType.PERSIST, CascadeType.MERGE,
                      CascadeType.REFRESH, CascadeType.DETACH})
@JoinColumn(name = "instructor_id")
private Instructor instructor;
```

- **`@ManyToOne`** – a course belongs to one instructor.
- **`@JoinColumn(name = "instructor_id")`** specifies the foreign key column in the `course` table.
- **`cascade`** – similar to the one side, we omit `REMOVE`.

### 🎯 Owning Side vs Inverse Side

| Side        | Entity     | Role                                    | Annotation              |
|-------------|------------|-----------------------------------------|-------------------------|
| **Owning**  | `Course`   | Holds the foreign key (`instructor_id`) | `@JoinColumn` |
| **Inverse** | `Instructor` | Uses `mappedBy` to refer to the owning side's field | `@OneToMany(mappedBy = "...")` |

The owning side is responsible for updating the foreign key. Any changes to the relationship (e.g., assigning a course to an instructor) must be done on the owning side.

### 💥 Cascade Types

We carefully selected cascade types to avoid unintended deletions:

- **`PERSIST`** – when saving an instructor, also save its courses.
- **`MERGE`** – when updating an instructor, update its courses.
- **`REFRESH`** – refresh courses when refreshing instructor.
- **`DETACH`** – detach courses when detaching instructor.
- **`REMOVE`** is **excluded** so that deleting an instructor does **not** delete its courses. This allows courses to exist independently or be reassigned.

The same cascade set is applied on both sides for consistency.

### ⚡ Fetch Types: LAZY vs EAGER

| Fetch Type | Behavior                                      | Pros/Cons                          |
|------------|-----------------------------------------------|-------------------------------------|
| **LAZY**   | Collection/association is loaded only when accessed | ✅ Saves memory and performance     |
| **EAGER**  | Collection/association is loaded immediately with the parent entity | ❌ Can lead to unnecessary joins and large data loads |

In this project, we use **`FetchType.LAZY`** for `courses`. This is the default for `@OneToMany` and `@ManyToMany`. However, accessing the collection outside a persistence context (e.g., after the transaction ends) causes a `LazyInitializationException`. We address this with two approaches:

1. **Separate query** – explicitly fetch courses using a custom query (`findCoursesByInstructorId`).
2. **`JOIN FETCH`** – load the instructor and its courses in a single query using JPQL's `JOIN FETCH`.

### 🚫 Handling LazyInitializationException

We provide two DAO methods to safely retrieve instructors with their courses:

#### `findCoursesByInstructorId(Long id)`
```java
public List<Course> findCoursesByInstructorId(Long id) {
    TypedQuery<Course> query = entityManager.createQuery(
            "from Course where instructor.id = :data", Course.class);
    query.setParameter("data", id);
    return query.getResultList();
}
```
This method performs a separate query for courses after retrieving the instructor, ensuring the courses are loaded in a persistence context.

#### `findInstructorByIdJoinFetch(Long id)`
```java
public Instructor findInstructorByIdJoinFetch(Long id) {
    TypedQuery<Instructor> query = entityManager.createQuery(
            "select i from Instructor i "
          + "join fetch i.instructorDetail "
          + "join fetch i.courses", Instructor.class);
    return query.getSingleResult();
}
```
Using `JOIN FETCH` forces Hibernate to retrieve the instructor, its detail, and its courses in a single SQL query with outer joins. This eagerly loads everything, avoiding `LazyInitializationException`.

### 🤝 Convenience Methods for Bidirectional Sync

To keep both sides of the relationship in sync, we added a helper method in `Instructor`:

```java
public void addCourse(Course course) {
    if (courses == null) {
        courses = new ArrayList<>();
    }
    courses.add(course);
    course.setInstructor(this);  // sets the foreign key side
}
```

This method ensures that when we add a course to an instructor, the course's `instructor` reference is also set, maintaining consistency. It is used in `createInstructorWithCourses`.

---

## 🔍 Code Walkthrough

### 1️⃣ Entities

#### `Instructor.java` (One side)
```java
@Entity
@Table(name = "instructor")
public class Instructor {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "first_name")
    private String firstName;
    @Column(name = "last_name")
    private String lastName;
    private String email;

    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "instructor_detail_id")
    private InstructorDetail instructorDetail;

    @OneToMany(mappedBy = "instructor",
               fetch = FetchType.LAZY,
               cascade = {CascadeType.PERSIST, CascadeType.MERGE,
                          CascadeType.REFRESH, CascadeType.DETACH})
    private List<Course> courses;

    // constructors, getters, setters, toString()

    public void addCourse(Course course) {
        if (courses == null) courses = new ArrayList<>();
        courses.add(course);
        course.setInstructor(this);
    }
}
```

#### `Course.java` (Many side)
```java
@Entity
@Table(name = "course")
public class Course {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String title;

    @ManyToOne(cascade = {CascadeType.PERSIST, CascadeType.MERGE,
                          CascadeType.REFRESH, CascadeType.DETACH})
    @JoinColumn(name = "instructor_id")
    private Instructor instructor;

    // constructors, getters, setters, toString()
}
```

#### `InstructorDetail.java` (unchanged from bidirectional example)

### 2️⃣ DAO Layer

#### `AppDAO.java` – Interface
```java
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
}
```

#### `AppDAOImpl.java` – Implementation (highlights)

**Find courses for an instructor:**
```java
@Override
public List<Course> findCoursesByInstructorId(Long id) {
    TypedQuery<Course> query = entityManager.createQuery(
            "from Course where instructor.id = :data", Course.class);
    query.setParameter("data", id);
    return query.getResultList();
}
```

**Find instructor with courses using JOIN FETCH:**
```java
@Override
public Instructor findInstructorByIdJoinFetch(Long id) {
    TypedQuery<Instructor> query = entityManager.createQuery(
            "select i from Instructor i "
          + "join fetch i.instructorDetail "
          + "join fetch i.courses", Instructor.class);
    query.setParameter("id", id);
    return query.getSingleResult();
}
```

**Delete instructor (breaking course associations):**
```java
@Override
@Transactional
public void deleteInstructorById(Long id) {
    Instructor instructor = findInstructorById(id);
    List<Course> courses = instructor.getCourses();
    // Break association for all courses to avoid foreign key issues
    for (Course course : courses) {
        course.setInstructor(null);
    }
    entityManager.remove(instructor);
}
```
- Setting `course.setInstructor(null)` removes the link to the instructor, preventing foreign key constraint violations when the instructor is deleted.

**Delete course:**
```java
@Override
@Transactional
public void deleteCourseById(Long id) {
    Course course = findCourseById(id);
    entityManager.remove(course);
}
```
- Since cascade does **not** include `REMOVE`, deleting a course does not affect the instructor.

### 3️⃣ Application Runner

`CruddemoApplication` contains several demo methods, each commented for individual execution:

- **`createInstructorWithCourses`** – creates an instructor, detail, and two courses; uses `addCourse` to set up the bidirectional relationship; saves all via cascade.
- **`findInstructorWithCourses`** – tries to load instructor with courses (will trigger LazyInitializationException because courses are accessed outside transaction if not fetched). Actually this method would fail; better to use the join fetch or separate query methods.
- **`findCoursesForInstructor`** – demonstrates retrieving courses via a separate query.
- **`findInstructorWithCoursesJoinFetch`** – uses `JOIN FETCH` to load everything in one query.
- **`updateInstructor`** and **`updateCourse`** – show how to update entities using `merge`.
- **`deleteCourse`** – deletes a course by id.

Example: `createInstructorWithCourses`
```java
private void createInstructorWithCourses(AppDAO appDAO) {
    Instructor instructor = new Instructor("Judith", "Sanabria", "judith@luv2code.com");
    InstructorDetail instructorDetail = new InstructorDetail("http://jsf.com/youtube", "Teaching");
    instructor.setInstructorDetail(instructorDetail);

    Course course01 = new Course("Spanish");
    Course course02 = new Course("English");

    instructor.addCourse(course01);
    instructor.addCourse(course02);

    System.out.println("Saving instructor: " + instructor);
    System.out.println("The courses: " + instructor.getCourses());
    appDAO.saveInstructor(instructor); // cascade persists courses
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

1. **Clone the repository** (if applicable) or navigate to the project folder.
2. **Create the database** in MySQL:
   ```sql
   CREATE DATABASE hb-01-one-to-one-uni;
   ```
3. **Update database credentials** in `application.properties` if needed:
   ```properties
   spring.datasource.url=jdbc:mysql://localhost:3306/hb-01-one-to-one-uni
   spring.datasource.username=springstudent
   spring.datasource.password=springstudent
   ```
4. **Build the project**:
   ```bash
   mvn clean install
   ```
5. **Run the application**:
   ```bash
   mvn spring-boot:run
   ```
6. **Observe the console output** – Hibernate will log SQL statements (thanks to logging level `trace`).

### Sample Console Output (Create Instructor with Courses)

```
Saving instructor: Instructor{id=null, firstName='Judith', lastName='Sanabria', email='judith@luv2code.com', instructorDetail=InstructorDetail{id=null, youtubeChannel='http://jsf.com/youtube', hobby='Teaching'}}
The courses: [Course{id=null, title='Spanish'}, Course{id=null, title='English'}]
Hibernate: insert into instructor_detail (hobby, youtube_channel) values (?, ?)
Hibernate: insert into instructor (email, first_name, instructor_detail_id, last_name) values (?, ?, ?, ?)
Hibernate: insert into course (title, instructor_id) values (?, ?)
Hibernate: insert into course (title, instructor_id) values (?, ?)
Done!
```

---

## ✅ Conclusion

This project illustrates a complete **one-to-many / many-to-one bidirectional mapping** using Spring Boot, JPA, and Hibernate. Key takeaways:

- Use `@OneToMany` (inverse side) with `mappedBy` and `@ManyToOne` (owning side) with `@JoinColumn` to define the relationship.
- Choose **cascade types** carefully to control operation propagation; avoid cascading `REMOVE` if you want independent child entities.
- Prefer **LAZY fetching** for collections to optimize performance, but be aware of `LazyInitializationException`.
- Use **separate queries** or **JOIN FETCH** to load associated data within a persistence context.
- Implement **convenience methods** like `addCourse` to keep both sides of the relationship synchronized.
- When deleting a parent entity, **break the foreign key associations** on child entities first to avoid constraint violations.

Feel free to uncomment the demo methods in `CommandLineRunner` to explore each scenario. Extend the project by adding more complex queries, services, or even a web layer.

---

📌 **Note**: For production applications, move `@Transactional` to a service layer and add proper exception handling. The logging level is set to `warn` for the root logger to reduce noise, but SQL binding is shown for learning purposes.

**Happy Coding!** 🎉