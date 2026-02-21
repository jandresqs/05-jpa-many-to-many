# 🔗 Bidirectional One-to-One Mapping with JPA/Hibernate in Spring Boot

![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.1.5-brightgreen?style=flat&logo=spring) ![JPA](https://img.shields.io/badge/JPA-Jakarta%20Persistence-blue) ![Hibernate](https://img.shields.io/badge/Hibernate-6.2-orange) ![MySQL](https://img.shields.io/badge/MySQL-8.0-blue?logo=mysql) ![Maven](https://img.shields.io/badge/Maven-3.9-red?logo=apache-maven)

This project extends the unidirectional one-to-one relationship to a **bidirectional one-to-one mapping** between `Instructor` and `InstructorDetail` entities. It demonstrates how to navigate from both sides, manage the foreign key, and handle cascading operations properly.

---

## 📋 Table of Contents

- [Technologies Used](#technologies-used)
- [Project Structure](#project-structure)
- [Database Schema](#database-schema)
- [Key Concepts](#key-concepts)
    - [Bidirectional @OneToOne](#bidirectional-onetoone)
    - [Owning Side vs Inverse Side](#owning-side-vs-inverse-side)
    - [Cascade Types](#cascade-types)
    - [DAO Pattern & @Transactional](#dao-pattern--transactional)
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
│       ├── Instructor.java                  # Instructor entity (owning side)
│       └── InstructorDetail.java            # InstructorDetail entity (inverse side)
└── src/main/resources/
    └── application.properties               # DB & logging config
```

---

## 🗄️ Database Schema

The database schema remains the same as in unidirectional mapping:

```
+-------------------+          +----------------------+
|   instructor      |          |  instructor_detail   |
+-------------------+          +----------------------+
| id (PK)           |◄---------| id (PK)              |
| first_name        |          | youtube_channel      |
| last_name         |          | hobby                 |
| email             |          +----------------------+
| instructor_detail_id (FK)    |
+-------------------+
```

- **Primary keys** are auto-generated.
- The `instructor_detail_id` column in `instructor` is a foreign key to `instructor_detail(id)`.
- The foreign key is managed by the **owning side** (`Instructor`).

---

## 🔑 Key Concepts

### 🔄 Bidirectional @OneToOne

In a bidirectional relationship, both entities have a reference to each other. This allows you to navigate from `Instructor` to `InstructorDetail` and vice versa.

#### Owner Side (`Instructor`)
```java
@OneToOne(cascade = CascadeType.ALL)
@JoinColumn(name = "instructor_detail_id")
private InstructorDetail instructorDetail;
```

- **`@JoinColumn`** specifies the foreign key column in the `instructor` table.
- This side is responsible for managing the foreign key.

#### Inverse Side (`InstructorDetail`)
```java
@OneToOne(mappedBy = "instructorDetail")
private Instructor instructor;
```

- **`mappedBy`** indicates that the `instructorDetail` field in the `Instructor` entity owns the relationship.
- No foreign key is managed from this side; it's just a reference.

### 🎯 Owning Side vs Inverse Side

| Side        | Role                                  | Annotation              |
|-------------|---------------------------------------|-------------------------|
| **Owning**  | Holds the foreign key (`instructor_detail_id`) | `@JoinColumn` |
| **Inverse** | Uses `mappedBy` to refer to the owning side's field | `mappedBy` |

The owning side is the one that Hibernate looks at to persist/update the foreign key relationship.

### 💥 Cascade Types

In this bidirectional setup, we still use `CascadeType.ALL` on the owning side. This means any operation (persist, merge, remove, refresh, detach) performed on an `Instructor` will be cascaded to its `InstructorDetail`.

However, when deleting an `InstructorDetail` independently, you may want to **break the link** to avoid foreign key constraint violations. The code includes a commented line:
```java
// instructorDetail.setInstructor(null);
```
Uncommenting this line before removal ensures the foreign key in the `instructor` table is set to `NULL`, allowing the `instructor_detail` row to be deleted without affecting the `instructor` row.

Alternatively, you can customize the cascade types on the inverse side to exclude `REMOVE`:
```java
@OneToOne(mappedBy = "instructorDetail",
          cascade = {CascadeType.DETACH, CascadeType.MERGE,
                     CascadeType.PERSIST, CascadeType.REFRESH})
private Instructor instructor;
```
This would prevent the `instructor` from being deleted when its detail is removed.

### 🧠 DAO Pattern & @Transactional

- The DAO interface (`AppDAO`) defines methods for both entities.
- The implementation (`AppDAOImpl`) uses `EntityManager` for database operations.
- `@Repository` marks the DAO for component scanning and exception translation.
- `@Transactional` ensures each modifying operation runs within a transaction.

New methods added for bidirectional operations:
- `findInstructorDetailById(Long id)`
- `deleteInstructorDetailById(Long id)`

---

## 🔍 Code Walkthrough

### 1️⃣ Entities

#### `Instructor.java` (Owning Side)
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

    // constructors, getters, setters, toString()
}
```

#### `InstructorDetail.java` (Inverse Side)
```java
@Entity
@Table(name = "instructor_detail")
public class InstructorDetail {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "youtube_channel")
    private String youtubeChannel;

    private String hobby;

    @OneToOne(mappedBy = "instructorDetail")
    private Instructor instructor;

    // constructors, getters, setters, toString()
}
```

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
}
```

#### `AppDAOImpl.java` – Implementation
```java
@Repository
public class AppDAOImpl implements AppDAO {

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
    @Transactional
    public void saveInstructor(Instructor instructor) {
        entityManager.persist(instructor);  // cascades to detail
    }

    @Override
    @Transactional
    public void deleteInstructorById(Long id) {
        Instructor instructor = findInstructorById(id);
        entityManager.remove(instructor);    // cascades delete to detail
    }

    @Override
    public InstructorDetail findInstructorDetailById(Long id) {
        return entityManager.find(InstructorDetail.class, id);
    }

    @Override
    @Transactional
    public void deleteInstructorDetailById(Long id) {
        InstructorDetail instructorDetail = findInstructorDetailById(id);

        // Break bidirectional link to avoid foreign key issues
        // instructorDetail.getInstructor().setInstructorDetail(null);
        // OR
        // instructorDetail.setInstructor(null);

        entityManager.remove(instructorDetail);
    }
}
```

### 3️⃣ Application Runner

`CruddemoApplication` provides several demo methods:

```java
@Bean
public CommandLineRunner commandLineRunner(AppDAO appDAO) {
    return runner -> {
        createInstructor(appDAO);
        // findInstructor(appDAO);
        // deleteInstructor(appDAO);
        // findInstructorDetail(appDAO);
        // deleteInstructorDetail(appDAO);
    };
}
```

- **`createInstructor`** – creates an `Instructor` and its `InstructorDetail`, associates them bidirectionally (by setting both sides), and saves.
- **`findInstructor`** – retrieves an `Instructor` by id, prints both entities.
- **`deleteInstructor`** – deletes an `Instructor` (cascade deletes detail).
- **`findInstructorDetail`** – retrieves an `InstructorDetail` by id, prints it.
- **`deleteInstructorDetail`** – deletes an `InstructorDetail`; currently breaks the link (commented) to avoid constraint violation.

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

### Sample Console Output (Create & Find)

```
Saving instructor: Instructor{id=null, firstName='Angel', lastName='Roa', email='angel@luv2code.com', instructorDetail=null}
Hibernate: insert into instructor_detail (hobby, youtube_channel) values (?, ?)
Hibernate: insert into instructor (email, first_name, instructor_detail_id, last_name) values (?, ?, ?, ?)
Done!
Finding instructor detail with id: 1
Hibernate: select ... from instructor_detail ... where id=?
InstructorDetail{id=1, youtubeChannel='http://angelroa.com/youtube', hobby='Reading'}
```

---

## ✅ Conclusion

This project demonstrates a **bidirectional one-to-one mapping** using Spring Boot, JPA, and Hibernate. Key takeaways:

- Use `@OneToOne` with `@JoinColumn` on the **owning side** (the one with the foreign key).
- Use `@OneToOne(mappedBy = "...")` on the **inverse side** to complete the bidirectional relationship.
- **Cascade types** control how operations propagate; `CascadeType.ALL` simplifies persistence but requires care during deletion of the inverse side.
- Breaking the link (`setInstructor(null)`) before deleting an inverse entity avoids foreign key constraint issues.
- The DAO pattern with `EntityManager` provides a clean separation of concerns.

Feel free to uncomment methods in `CommandLineRunner` to test different scenarios, or extend the project with custom queries and service layers.

---

📌 **Note**: For production applications, move `@Transactional` to a service layer and add proper exception handling. The logging level is set to `warn` for the root logger to reduce noise, but SQL binding is shown for learning purposes.

**Happy Coding!** 🎉