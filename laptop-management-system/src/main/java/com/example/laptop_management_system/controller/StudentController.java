package com.example.laptop_management_system.controller;

import com.example.laptop_management_system.domain.Student;
import com.example.laptop_management_system.service.StudentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/api/students")
public class StudentController {

    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    @PostMapping("/save")
    public ResponseEntity<String> save(@Valid @RequestBody Student student) {
        String message = studentService.save(student);
        return new ResponseEntity<>(message, HttpStatus.CREATED);
    }

    @GetMapping("/all")
    public ResponseEntity<List<Student>> findAll() {
        return new ResponseEntity<>(studentService.findAll(), HttpStatus.OK);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> findById(@PathVariable UUID id) {
        Optional<Student> student = studentService.findById(id);
        if (student.isEmpty()) {
            return new ResponseEntity<>("The student with that id does not exist", HttpStatus.NOT_FOUND);
        }
        return new ResponseEntity<>(student.get(), HttpStatus.OK);
    }

    @GetMapping("/by-faculty")
    public ResponseEntity<List<Student>> findByFaculty(@RequestParam String faculty) {
        return new ResponseEntity<>(studentService.findByFaculty(faculty), HttpStatus.OK);
    }

    @GetMapping("/of-custodian/{custodianId}")
    public ResponseEntity<?> findOfCustodian(@PathVariable UUID custodianId) {
        Optional<List<Student>> students = studentService.findOfCustodian(custodianId);
        if (students.isEmpty()) {
            return new ResponseEntity<>("The custodian with that id does not exist", HttpStatus.NOT_FOUND);
        }
        return new ResponseEntity<>(students.get(), HttpStatus.OK);
    }

    @PutMapping("/update/{id}")
    public ResponseEntity<String> update(@PathVariable UUID id,@Valid @RequestBody Student student) {
        String message = studentService.update(id, student);
        if (message.contains("does not exist")) {
            return new ResponseEntity<>(message, HttpStatus.NOT_FOUND);
        }
        return new ResponseEntity<>(message, HttpStatus.OK);
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<String> delete(@PathVariable UUID id) {
        String message = studentService.delete(id);
        if (message.contains("does not exist")) {
            return new ResponseEntity<>(message, HttpStatus.NOT_FOUND);
        }
        if (message.startsWith("Cannot delete")) {
            return new ResponseEntity<>(message, HttpStatus.CONFLICT);
        }
        return new ResponseEntity<>(message, HttpStatus.OK);
    }
}