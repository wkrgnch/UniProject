package ru.uniproject.user.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.uniproject.user.entity.Customer;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    List<Customer> findAllByOrderByOrganizationNameAsc();
}
