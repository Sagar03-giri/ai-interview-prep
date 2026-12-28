package com.aiinterviewprep.app.config;

import com.aiinterviewprep.app.entity.Question;
import com.aiinterviewprep.app.repository.QuestionRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seedQuestions(QuestionRepository questionRepository) {
        return args -> {
            if (questionRepository.count() > 0) {
                return;
            }

            List<Question> initialQuestions = List.of(
                new Question(
                    "What is the difference between HashMap and LinkedHashMap?",
                    "Collections",
                    "Medium",
                    "HashMap stores key-value pairs using hashing without maintaining insertion order and allows one null key. LinkedHashMap extends HashMap and maintains a doubly-linked list of entries to preserve insertion order (or access order).",
                    "hashing,insertion order,doubly-linked list,null key"
                ),
                new Question(
                    "What is the difference between == and .equals() in Java?",
                    "Core Java",
                    "Easy",
                    "== checks reference equality (whether two references point to the same object in memory), whereas .equals() compares logical/value equality as overridden by classes like String.",
                    "reference,value,memory,override,string"
                ),
                new Question(
                    "Explain the four pillars of OOP with real-world examples.",
                    "OOP",
                    "Easy",
                    "Encapsulation bundles data and methods inside a class with access control; Inheritance reuses code via parent-child classes; Polymorphism allows one interface/method name to take multiple forms (overloading/overriding); Abstraction hides internal details and exposes essentials.",
                    "encapsulation,inheritance,polymorphism,abstraction,overriding"
                ),
                new Question(
                    "Explain the concept of Spring Dependency Injection and IoC.",
                    "Spring Boot",
                    "Medium",
                    "Inversion of Control (IoC) delegates object creation and lifecycle management to the Spring container instead of using new manually. Dependency Injection (DI) supplies required dependencies into a bean via constructor, setter, or field injection.",
                    "ioc,container,bean,constructor,dependency"
                ),
                new Question(
                    "What is the purpose of @Autowired and why is constructor injection preferred?",
                    "Spring Boot",
                    "Easy",
                    "@Autowired tells Spring to resolve and inject a matching bean. Constructor injection is preferred because it makes required dependencies mandatory, supports immutability (final fields), and simplifies unit testing.",
                    "bean,constructor,final,immutability,testing"
                ),
                new Question(
                    "Why are Strings immutable in Java and how does the String Pool work?",
                    "Core Java",
                    "Hard",
                    "Strings are immutable for security, thread safety, caching hashCode, and String Pool sharing. String literals are stored in the JVM String Constant Pool to avoid duplicate allocations.",
                    "immutable,string pool,thread safety,security,hashcode"
                )
            );

            questionRepository.saveAll(initialQuestions);
        };
    }
}