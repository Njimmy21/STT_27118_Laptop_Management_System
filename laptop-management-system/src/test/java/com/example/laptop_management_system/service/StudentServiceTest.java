package com.example.laptop_management_system.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.laptop_management_system.domain.Student;
import com.example.laptop_management_system.repository.CustodianRepository;
import com.example.laptop_management_system.repository.LoanRepository;
import com.example.laptop_management_system.repository.StudentRepository;

@ExtendWith(MockitoExtension.class)
class StudentServiceTest {

    @Mock
    StudentRepository studentRepository;

    @Mock
    CustodianRepository custodianRepository;

    @Mock
    LoanRepository loanRepository;

    @InjectMocks
    StudentService service;

    @Test
    @DisplayName("UT-40 delete student: an unknown id is refused")
    void deleteUnknown() {
        UUID id = UUID.randomUUID();
        when(studentRepository.existsById(id)).thenReturn(false);

        assertEquals("The student with that id does not exist", service.delete(id));
    }

    @Test
    @DisplayName("UT-41 delete student: a student with loans cannot be deleted")
    void deleteWithLoans() {
        UUID id = UUID.randomUUID();
        when(studentRepository.existsById(id)).thenReturn(true);
        when(loanRepository.existsByStudentId(id)).thenReturn(true);

        String result = service.delete(id);

        assertTrue(result.startsWith("Cannot delete"));
        verify(studentRepository, never()).deleteById(any());
    }

    @Test
    @DisplayName("UT-42 delete student: a student without loans is deleted")
    void deleteOk() {
        UUID id = UUID.randomUUID();
        when(studentRepository.existsById(id)).thenReturn(true);
        when(loanRepository.existsByStudentId(id)).thenReturn(false);

        assertEquals("Student deleted successfully", service.delete(id));
        verify(studentRepository).deleteById(id);
    }

    @Test
    @DisplayName("UT-43 students of a custodian: an unknown custodian gives an empty result")
    void ofCustodianUnknown() {
        UUID id = UUID.randomUUID();
        when(custodianRepository.existsById(id)).thenReturn(false);

        assertTrue(service.findOfCustodian(id).isEmpty());
    }

    @Test
    @DisplayName("UT-44 students of a custodian: a known custodian returns the list")
    void ofCustodianKnown() {
        UUID id = UUID.randomUUID();
        Student s = new Student();
        when(custodianRepository.existsById(id)).thenReturn(true);
        when(studentRepository.findStudentsOfCustodian(id)).thenReturn(List.of(s));

        Optional<List<Student>> result = service.findOfCustodian(id);

        assertTrue(result.isPresent());
        assertEquals(1, result.get().size());
    }
}