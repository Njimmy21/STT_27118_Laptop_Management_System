package com.example.laptop_management_system.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.laptop_management_system.domain.Laptop;
import com.example.laptop_management_system.domain.LaptopStatus;
import com.example.laptop_management_system.domain.Loan;
import com.example.laptop_management_system.domain.LoanStatus;
import com.example.laptop_management_system.repository.ConditionReportRepository;
import com.example.laptop_management_system.repository.LaptopRepository;
import com.example.laptop_management_system.repository.LoanRepository;

@Service
public class LoanService {

    private final LoanRepository loanRepository;
    private final ConditionReportRepository conditionReportRepository;
    private final LaptopRepository laptopRepository;

    public LoanService(LoanRepository loanRepository,
                       ConditionReportRepository conditionReportRepository,
                       LaptopRepository laptopRepository) {
        this.loanRepository = loanRepository;
        this.conditionReportRepository = conditionReportRepository;
        this.laptopRepository = laptopRepository;
    }

    public String save(Loan loan) {
        if (loan.getLoanDate() == null) {
            return "Loan date is required";
        }
        if (loan.getCustodian() == null || loan.getCustodian().getId() == null) {
            return "Custodian is required";
        }
        if (loan.getStudent() == null || loan.getStudent().getId() == null) {
            return "Student is required";
        }
        if (loan.getLaptop() == null || loan.getLaptop().getId() == null) {
            return "Laptop is required";
        }
        Optional<Laptop> laptop = laptopRepository.findById(loan.getLaptop().getId());
        if (laptop.isEmpty()) {
            return "The laptop with that id does not exist";
        }
        if (laptop.get().getStatus() != LaptopStatus.AVAILABLE) {
            return "That laptop is not available, its status is " + laptop.get().getStatus();
        }
        loan.setLaptop(laptop.get());
        loan.setSerialNumber(laptop.get().getSerialNumber());
        if (loan.getDaysRequested() < 1) {
            return "Days requested must be at least 1";
        }
        if (loan.getLoanDate().isBefore(LocalDate.now())) {
            return "Loan date cannot be in the past";
        }
        boolean laptopBusy = loanRepository.existsBySerialNumberAndStatusIn(
                loan.getSerialNumber(), List.of(LoanStatus.REQUESTED, LoanStatus.ISSUED));
        if (laptopBusy) {
            return "That laptop is already on loan";
        }
        boolean busy = loanRepository.existsByCustodianIdAndLoanDateAndStatusNot(
                loan.getCustodian().getId(), loan.getLoanDate(), LoanStatus.REFUSED);
        if (busy) {
            return "Custodian already has a loan on that date";
        }
        loan.setStatus(LoanStatus.REQUESTED);
        loanRepository.save(loan);
        return "Loan saved successfully";
    }

    public List<Loan> findAll() {
        return loanRepository.findAll();
    }

    public Optional<Loan> findById(UUID id) {
        return loanRepository.findById(id);
    }

    public String update(UUID id, Loan loan) {
        Optional<Loan> existing = loanRepository.findById(id);
        if (existing.isEmpty()) {
            return "The loan with that id does not exist";
        }
        Loan toUpdate = existing.get();
        toUpdate.setLoanDate(loan.getLoanDate());
        toUpdate.setSerialNumber(loan.getSerialNumber());
        toUpdate.setDaysRequested(loan.getDaysRequested());
        loanRepository.save(toUpdate);
        return "Loan updated successfully";
    }

    public String delete(UUID id) {
        Optional<Loan> loan = loanRepository.findById(id);
        if (loan.isEmpty()) {
            return "The loan with that id does not exist";
        }
        if (loan.get().getStatus() == LoanStatus.ISSUED) {
            return "Cannot delete: that loan is still ISSUED, return it first";
        }
        if (conditionReportRepository.existsByLoan(loan.get())) {
            return "That loan has condition reports, delete them first";
        }
        loanRepository.deleteById(id);
        return "Loan deleted successfully";
    }

    public List<Loan> findByStatus(LoanStatus status) {
        return loanRepository.findByStatusOrderByLoanDateAsc(status);
    }

    public List<Loan> findBetween(LocalDate start, LocalDate end) {
        return loanRepository.findByLoanDateBetweenOrderByLoanDateAsc(start, end);
    }

    @Transactional
    public String updateStatus(UUID id, LoanStatus newStatus) {
        Optional<Loan> existing = loanRepository.findById(id);
        if (existing.isEmpty()) {
            return "The loan with that id does not exist";
        }
        Loan loan = existing.get();
        LoanStatus current = loan.getStatus();

        boolean allowed = false;
        if (current == LoanStatus.REQUESTED) {
            allowed = newStatus == LoanStatus.ISSUED || newStatus == LoanStatus.REFUSED;
        } else if (current == LoanStatus.ISSUED) {
            allowed = newStatus == LoanStatus.RETURNED || newStatus == LoanStatus.REFUSED;
        }

        if (!allowed) {
            return "Cannot change status from " + current + " to " + newStatus;
        }

        Laptop laptop = loan.getLaptop();
        if (newStatus == LoanStatus.ISSUED && laptop != null) {
            if (laptop.getStatus() != LaptopStatus.AVAILABLE) {
                return "Cannot issue: the laptop status is " + laptop.getStatus();
            }
            laptop.setStatus(LaptopStatus.ASSIGNED);
            laptopRepository.save(laptop);
        }
        if (current == LoanStatus.ISSUED && laptop != null
                && (newStatus == LoanStatus.RETURNED || newStatus == LoanStatus.REFUSED)
                && laptop.getStatus() == LaptopStatus.ASSIGNED) {
            laptop.setStatus(LaptopStatus.AVAILABLE);
            laptopRepository.save(laptop);
        }

        loan.setStatus(newStatus);
        loanRepository.save(loan);
        return "Loan status updated successfully";
    }

    public List<Object[]> countLoansByStatus() {
        return loanRepository.countLoansByStatus();
    }

    @Transactional
    public String cancelDay(UUID custodianId, LocalDate date) {
        List<Loan> issued = loanRepository.findByCustodianIdAndLoanDateAndStatus(
                custodianId, date, LoanStatus.ISSUED);
        for (Loan l : issued) {
            Laptop laptop = l.getLaptop();
            if (laptop != null && laptop.getStatus() == LaptopStatus.ASSIGNED) {
                laptop.setStatus(LaptopStatus.AVAILABLE);
                laptopRepository.save(laptop);
            }
        }
        int count = loanRepository.cancelLoansOfDay(custodianId, date, LoanStatus.REFUSED, LoanStatus.RETURNED);
        return count + " loans cancelled";
    }

    public Page<Loan> findPage(Pageable pageable) {
        return loanRepository.findAll(pageable);
    }
}