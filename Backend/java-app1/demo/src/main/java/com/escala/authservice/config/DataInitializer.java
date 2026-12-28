package com.escala.authservice.config;

import com.escala.authservice.entity.Company;
import com.escala.authservice.entity.Employee;
import com.escala.authservice.entity.Role;
import com.escala.authservice.entity.User;
import com.escala.authservice.repository.CompanyRepository;
import com.escala.authservice.repository.EmployeeRepository;
import com.escala.authservice.repository.RoleRepository;
import com.escala.authservice.repository.UserRepository;
import com.escala.authservice.security.TenantAccessScope;
import com.escala.authservice.service.CompanyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Set;

@Configuration
@RequiredArgsConstructor
@Slf4j
public class DataInitializer {
    private final RoleRepository roleRepository;
    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final PasswordEncoder passwordEncoder;

    @Bean
    @ConditionalOnProperty(prefix = "application.seed", name = "enabled", havingValue = "true", matchIfMissing = true)
    CommandLineRunner seedDevelopmentData() {
        return args -> TenantAccessScope.callAsSystem(() -> {
            for (String roleName : List.of("ADMIN", "MANAGER", "USER", "OWNER", "LEAD", "MARKETING", "MANAGER_DIRETOR", "MANAGER_GERENTE", "MANAGER_COORDENADOR", "MANAGER_SUPERVISOR")) {
                roleRepository.findByName(roleName)
                        .orElseGet(() -> roleRepository.save(Role.builder().name(roleName).build()));
            }

            Company company = companyRepository.findBySlug(CompanyService.DEFAULT_COMPANY_SLUG)
                    .orElseGet(() -> companyRepository.save(Company.builder()
                            .name("Escala Demo")
                            .slug(CompanyService.DEFAULT_COMPANY_SLUG)
                            .theme("system")
                            .active(true)
                            .build()));

            Role adminRole = roleRepository.findByName("ADMIN").orElseThrow();
            Role userRole = roleRepository.findByName("USER").orElseThrow();

            User admin = userRepository.findByEmailAndCompanyId("admin@escala.local", company.getId())
                    .orElseGet(() -> userRepository.save(User.builder()
                            .username("admin")
                            .email("admin@escala.local")
                            .password(passwordEncoder.encode("Admin@123456"))
                            .roles(Set.of(adminRole))
                            .theme("system")
                            .active(true)
                            .company(company)
                            .build()));
            if (admin.getCompany() == null) {
                admin.setCompany(company);
                userRepository.save(admin);
            }

            User employeeUser = userRepository.findByEmailAndCompanyId("funcionario@escala.local", company.getId())
                    .orElseGet(() -> userRepository.save(User.builder()
                            .username("funcionario")
                            .email("funcionario@escala.local")
                            .password(passwordEncoder.encode("User@123456"))
                            .roles(Set.of(userRole))
                            .theme("system")
                            .active(true)
                            .company(company)
                            .build()));
            if (employeeUser.getCompany() == null) {
                employeeUser.setCompany(company);
                userRepository.save(employeeUser);
            }

            employeeRepository.findByEmailAndCompanySlug("funcionario@escala.local", company.getSlug())
                    .orElseGet(() -> employeeRepository.save(Employee.builder()
                            .fullName("Funcionario Demo")
                            .email("funcionario@escala.local")
                            .active(true)
                            .user(employeeUser)
                            .company(company)
                            .build()));

            // Seed sub-managers
            Role dirRole = roleRepository.findByName("MANAGER_DIRETOR").orElseThrow();
            Role gerRole = roleRepository.findByName("MANAGER_GERENTE").orElseThrow();
            Role coordRole = roleRepository.findByName("MANAGER_COORDENADOR").orElseThrow();
            Role supRole = roleRepository.findByName("MANAGER_SUPERVISOR").orElseThrow();

            userRepository.findByEmailAndCompanyId("dir@escala.local", company.getId())
                    .orElseGet(() -> userRepository.save(User.builder()
                            .username("Diretor")
                            .email("dir@escala.local")
                            .password(passwordEncoder.encode("Manager@123456"))
                            .roles(Set.of(dirRole))
                            .theme("system")
                            .active(true)
                            .company(company)
                            .build()));

            userRepository.findByEmailAndCompanyId("ger@escala.local", company.getId())
                    .orElseGet(() -> userRepository.save(User.builder()
                            .username("Gerente")
                            .email("ger@escala.local")
                            .password(passwordEncoder.encode("Manager@123456"))
                            .roles(Set.of(gerRole))
                            .theme("system")
                            .active(true)
                            .company(company)
                            .build()));

            userRepository.findByEmailAndCompanyId("coord@escala.local", company.getId())
                    .orElseGet(() -> userRepository.save(User.builder()
                            .username("Coordenador")
                            .email("coord@escala.local")
                            .password(passwordEncoder.encode("Manager@123456"))
                            .roles(Set.of(coordRole))
                            .theme("system")
                            .active(true)
                            .company(company)
                            .build()));

            userRepository.findByEmailAndCompanyId("sup@escala.local", company.getId())
                    .orElseGet(() -> userRepository.save(User.builder()
                            .username("Supervisor")
                            .email("sup@escala.local")
                            .password(passwordEncoder.encode("Manager@123456"))
                            .roles(Set.of(supRole))
                            .theme("system")
                            .active(true)
                            .company(company)
                            .build()));
            return null;
        });
    }
}
