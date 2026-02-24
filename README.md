# 🔗 One-to-Many Unidirectional Mapping with JPA/Hibernate in Spring Boot

![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.1.5-brightgreen?style=flat&logo=spring) ![JPA](https://img.shields.io/badge/JPA-Jakarta%20Persistence-blue) ![Hibernate](https://img.shields.io/badge/Hibernate-6.2-orange) ![MySQL](https://img.shields.io/badge/MySQL-8.0-blue?logo=mysql) ![Maven](https://img.shields.io/badge/Maven-3.9-red?logo=apache-maven)

This project now adds a **unidirectional one-to-many relationship** between `Course` and `Review`. A course can have many reviews, but reviews do **not** have a reference back to the course. This demonstrates how to map a one-to-many relationship where only the parent side knows about the children, using a foreign key in the child table without a bidirectional link.

---

## 📋 Table of Contents

- [Technologies Used](#technologies-used)
- [Project Structure](#project-structure)
- [Database Schema](#database-schema)
- [Key Concepts](#key-concepts)
    - [Unidirectional @OneToMany](#unidirectional-onetomany)
    - [@JoinColumn vs mappedBy](#joincolumn-vs-mappedby)
    - [Cascade Types](#cascade-types)
    - [Fetch Types: LAZY](#fetch-types-lazy)
    - [Handling LazyInitializationException](#handling-lazyinitializationexception)
    - [Convenience Methods](#convenience-methods)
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
│       └── Review.java                      # Review entity (new)
└── src/main/resources/
    └── application.properties               # DB & logging config
```

---

## 🗄️ Database Schema

The database now includes four tables: `instructor`, `instructor_detail`, `course`, and `review`.

```mermaid
erDiagram
    INSTRUCTOR ||--o| INSTRUCTOR_DETAIL : has
    INSTRUCTOR ||--o{ COURSE : teaches
    COURSE ||--o{ REVIEW : has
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
        bigint course_id FK   "Foreign key to course"
    }
```

- **`instructor`** and **`instructor_detail`** – same as before.
- **`course`** – contains `instructor_id` foreign key (many-to-one to instructor).
- **`review`** – contains `course_id` foreign key (many-to-one to course). This foreign key is managed by the `Course` entity in a **unidirectional** manner, meaning the `Review` entity has no reference to its course.

---

## 🔑 Key Concepts

### 🚀 Unidirectional @OneToMany

In a unidirectional one-to-many mapping, only the **parent** entity (`Course`) has a reference to the collection of children (`Review`). The child entity has **no reference back** to the parent.

```java
@OneToMany(fetch = FetchType.LAZY, cascade = CascadeType.ALL)
@JoinColumn(name = "course_id")
private List<Review> reviews;
```

- **`@OneToMany`** – indicates a one-to-many relationship.
- **`fetch = FetchType.LAZY`** – the collection is loaded on demand (default for `@OneToMany`).
- **`cascade = CascadeType.ALL`** – all operations (persist, merge, remove, refresh, detach) on a `Course` are cascaded to its `Review` entities. This means if you save a course, its reviews are automatically saved; if you delete a course, all its reviews are deleted.
- **`@JoinColumn(name = "course_id")`** – tells Hibernate to use a foreign key column named `course_id` in the `review` table to link back to the `course`. This is the **owning side** of the relationship (even though the child has no reference, the foreign key is in the child table).

### ⚖️ @JoinColumn vs mappedBy

| Approach                | Description                                                                 | Use Case                                      |
|-------------------------|-----------------------------------------------------------------------------|-----------------------------------------------|
| **`@JoinColumn`**       | Specifies the foreign key column in the child table. The parent owns the relationship via the FK. | Unidirectional one-to-many (parent knows children). |
| **`mappedBy`**          | Used on the inverse side of a bidirectional relationship. The other side owns the FK.           | Bidirectional one-to-many (both sides know each other). |

In this project, we use **`@JoinColumn`** on the `@OneToMany` in `Course` because we want a unidirectional relationship: courses know their reviews, but reviews do not know their course.

### 💥 Cascade Types

We use **`CascadeType.ALL`** for the `reviews` collection:

```java
@OneToMany(fetch = FetchType.LAZY, cascade = CascadeType.ALL)
```

This means any JPA operation performed on a `Course` will be cascaded to its `Review` entities:

- **`PERSIST`** – when saving a course, its reviews are also saved.
- **`MERGE`** – when updating a course, its reviews are updated.
- **`REMOVE`** – when deleting a course, all its reviews are deleted.
- **`REFRESH`** – when refreshing a course, its reviews are refreshed.
- **`DETACH`** – when detaching a course, its reviews are detached.

This is appropriate because reviews are tightly coupled to a course and should not exist independently.

### ⚡ Fetch Types: LAZY

The default fetch type for `@OneToMany` is **`LAZY`**. This means the collection of reviews is not loaded immediately when the course is retrieved. Instead, it is loaded only when the `getReviews()` method is called **within an active persistence context** (i.e., inside a transaction).

```java
@OneToMany(fetch = FetchType.LAZY, cascade = CascadeType.ALL)
```

### 🚫 Handling LazyInitializationException

Accessing a lazy collection outside a transaction throws `LazyInitializationException`. To safely retrieve a course with its reviews, we provide a dedicated DAO method that uses **`JOIN FETCH`**:

```java
@Override
public Course findCourseAndReviewsById(Long id) {
    TypedQuery<Course> query = entityManager.createQuery(
            "select c from Course c " +
            "join fetch c.reviews " +
            "where c.id = :data", Course.class);
    query.setParameter("data", id);
    return query.getSingleResult();
}
```

- **`join fetch`** instructs Hibernate to perform an SQL join and load the reviews immediately, populating the collection. This way, the reviews are available even after the transaction ends.

### 🤝 Convenience Methods

To easily add reviews to a course, we provide an `addReview` method in the `Course` entity:

```java
public void addReview(Review review) {
    if (reviews == null) {
        reviews = new ArrayList<>();
    }
    reviews.add(review);
    // No need to set the course on review because this is unidirectional
}
```

Because the relationship is unidirectional, we **do not** set any reference on the `Review` side. The foreign key will be managed by Hibernate based on the `@JoinColumn` annotation.

---

## 🔍 Code Walkthrough

### 1️⃣ Entities

#### `Course.java` (with reviews)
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

    @OneToMany(fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @JoinColumn(name = "course_id")
    private List<Review> reviews;

    // constructors, getters, setters, toString()

    public void addReview(Review review) {
        if (reviews == null) reviews = new ArrayList<>();
        reviews.add(review);
    }
}
```

#### `Review.java`
```java
@Entity
@Table(name = "review")
public class Review {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String comment;

    // constructors, getters, setters, toString()
    // No reference to Course – this is unidirectional
}
```

### 2️⃣ DAO Layer

#### `AppDAO.java` – Interface additions
```java
public interface AppDAO {
    // ... existing methods ...
    void saveCourse(Course course);
    Course findCourseAndReviewsById(Long id);
}
```

#### `AppDAOImpl.java` – Implementations
```java
@Override
@Transactional
public void saveCourse(Course course) {
    entityManager.persist(course);
}

@Override
public Course findCourseAndReviewsById(Long id) {
    TypedQuery<Course> query = entityManager.createQuery(
            "select c from Course c join fetch c.reviews where c.id = :data",
            Course.class);
    query.setParameter("data", id);
    return query.getSingleResult();
}
```

### 3️⃣ Application Runner

New demo methods in `CruddemoApplication`:

#### `createCourseAndReviews`
```java
private void createCourseAndReviews(AppDAO appDAO) {
    System.out.println("Creating course");
    Course course = new Course("Air Guitar - The Ultimate Guide");
    System.out.println("Creating reviews");
    Review review1 = new Review("Great course ... loved it!");
    Review review2 = new Review("Cool course, job well done!");
    course.addReview(review1);
    course.addReview(review2);
    appDAO.saveCourse(course);
    System.out.println("Saving the course with reviews");
    System.out.println(course);
    System.out.println(course.getReviews());
}
```

#### `retrieveCourseAndReviews`
```java
private void retrieveCourseAndReviews(AppDAO appDAO) {
    Course course = appDAO.findCourseAndReviewsById(10L);
    System.out.println("Retrieving course and reviews");
    System.out.println(course);
    System.out.println(course.getReviews());
}
```

#### `deleteCourseAndReviews`
```java
private void deleteCourseAndReviews(AppDAO appDAO) {
    Long id = 10L;
    System.out.println("Deleting course with id: " + id);
    appDAO.deleteCourseById(id);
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
   CREATE DATABASE hb-01-one-to-one-uni;
   ```
2. **Update database credentials** in `application.properties` if needed.
3. **Build and run**:
   ```bash
   mvn clean install
   mvn spring-boot:run
   ```
4. **Uncomment the desired method** in `commandLineRunner` to test:
    - `createCourseAndReviews` – creates a course with two reviews.
    - `retrieveCourseAndReviews` – fetches a course and its reviews using `JOIN FETCH`.
    - `deleteCourseAndReviews` – deletes a course (cascade deletes its reviews).

### Sample Console Output (Create)

```
Creating course
Creating reviews
Saving the course with reviews
Course{id=10, title='Air Guitar - The Ultimate Guide'}
[Review{id=11, comment='Great course ... loved it!'}, Review{id=12, comment='Cool course, job well done!'}]
Hibernate: insert into course (title, instructor_id) values (?, ?)
Hibernate: insert into review (comment, course_id) values (?, ?)
Hibernate: insert into review (comment, course_id) values (?, ?)
Done!
```

---

## ✅ Conclusion

This project now demonstrates a **unidirectional one-to-many mapping** between `Course` and `Review`. Key takeaways:

- Use `@OneToMany` with `@JoinColumn` to define a unidirectional relationship where the parent holds a collection of children and the foreign key is in the child table.
- Choose **cascade types** carefully; `CascadeType.ALL` is appropriate when children are tightly coupled to the parent.
- Prefer **LAZY fetching** for collections, but use **`JOIN FETCH`** in queries to load them eagerly when needed.
- Convenience methods like `addReview` simplify adding children while maintaining code clarity.
- Unidirectional relationships are simpler but may require explicit fetching strategies to avoid `LazyInitializationException`.

Feel free to uncomment the demo methods in `CommandLineRunner` to explore each scenario. Extend the project by adding more complex queries, services, or a web layer.

---

📌 **Note**: For production applications, move `@Transactional` to a service layer and add proper exception handling. The logging level is set to `warn` for the root logger to reduce noise, but SQL binding is shown for learning purposes.

**Happy Coding!** 🎉