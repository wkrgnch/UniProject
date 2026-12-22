package ru.uniproject.user.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.uniproject.user.entity.Role;

public interface RoleRepository extends JpaRepository<Role, String> {
}
