package ru.uniproject.user.service;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.uniproject.user.entity.Coordinator;
import ru.uniproject.user.entity.Customer;
import ru.uniproject.user.entity.Student;
import ru.uniproject.user.entity.Supervisor;
import ru.uniproject.user.repository.CoordinatorRepository;
import ru.uniproject.user.repository.CustomerRepository;
import ru.uniproject.user.repository.StudentRepository;
import ru.uniproject.user.repository.SupervisorRepository;
import ru.uniproject.user.repository.UserRepository;

@Service
@Transactional(readOnly = true)
public class DirectoryService {

    private final UserRepository users;
    private final CoordinatorRepository coordinators;
    private final SupervisorRepository supervisors;
    private final CustomerRepository customers;
    private final StudentRepository students;

    public DirectoryService(UserRepository users, CoordinatorRepository coordinators,
                            SupervisorRepository supervisors, CustomerRepository customers,
                            StudentRepository students) {
        this.users = users;
        this.coordinators = coordinators;
        this.supervisors = supervisors;
        this.customers = customers;
        this.students = students;
    }

    public Long userId(String email) {
        return users.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Пользователь не найден."))
                .getId();
    }

    public Coordinator coordinator(String email) {
        return coordinators.findById(userId(email))
                .orElseThrow(() -> new IllegalArgumentException("Профиль координатора не найден."));
    }

    public List<Supervisor> supervisors() {
        return supervisors.findAllByOrderByUser_FullNameAsc();
    }

    public List<Customer> customers() {
        return customers.findAllByOrderByOrganizationNameAsc();
    }

    @Transactional
    public Supervisor lockSupervisor(Long id) {
        return supervisors.findLockedById(id)
                .orElseThrow(() -> new IllegalArgumentException("Руководитель не найден."));
    }

    public Customer customer(Long id) {
        return customers.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Заказчик не найден."));
    }

    public List<Student> students() {
        return students.findAllByOrderByUser_FullNameAsc();
    }

    public Student student(String email) {
        return students.findById(userId(email))
                .orElseThrow(() -> new IllegalArgumentException("Профиль студента не найден."));
    }

    @Transactional
    public Student lockStudent(Long id) {
        return students.findLockedById(id)
                .orElseThrow(() -> new IllegalArgumentException("Студент не найден."));
    }
}
