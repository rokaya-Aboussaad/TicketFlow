package com.ticketflow.customerservice.service;

import com.ticketflow.customerservice.dto.CustomerRequest;
import com.ticketflow.customerservice.entities.Customer;
import com.ticketflow.customerservice.exceptions.CustomerNotFoundException;
import com.ticketflow.customerservice.exceptions.DuplicateEmailException;
import com.ticketflow.customerservice.repos.CustomerRepo;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CustomerService {

    private final CustomerRepo repo;

    public CustomerService(CustomerRepo repo) {
        this.repo = repo;
    }

    public Customer create(CustomerRequest request) {
        String email = normalize(request.email());
        if (repo.existsByEmail(email)) {
            throw new DuplicateEmailException(email);
        }
        return repo.save(new Customer(request.firstName(), request.lastName(), email, request.phone()));
    }

    @Transactional(readOnly = true)
    public Customer get(Long id) {
        return repo.findById(id).orElseThrow(() -> new CustomerNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public List<Customer> list() {
        return repo.findAll();
    }

    public Customer update(Long id, CustomerRequest request) {
        Customer customer = get(id);
        String email = normalize(request.email());
        if (!customer.getEmail().equals(email) && repo.existsByEmail(email)) {
            throw new DuplicateEmailException(email);
        }
        customer.update(request.firstName(), request.lastName(), email, request.phone());
        return customer;
    }

    // Profil du compte connecté, créé à la première visite à partir des informations du jeton
    public Customer forAccount(String subject, String email, boolean emailVerified, String firstName, String lastName) {
        var linked = repo.findByExternalId(subject);
        if (linked.isPresent()) return linked.get();
        if (email == null) throw new IllegalArgumentException("Le compte n'a pas d'adresse e-mail");
        String address = normalize(email);
        var existing = repo.findByEmail(address);
        if (existing.isPresent()) {
            // Une adresse non vérifiée ne doit pas donner accès au profil d'un autre
            if (!emailVerified) throw new DuplicateEmailException(address);
            existing.get().linkAccount(subject);
            return existing.get();
        }
        Customer customer = new Customer(
            firstName == null ? "" : firstName,
            lastName == null ? "" : lastName,
            address,
            null
        );
        customer.linkAccount(subject);
        return repo.save(customer);
    }

    @Transactional(readOnly = true)
    public Long idForAccount(String subject) {
        return repo.findByExternalId(subject).map(Customer::getId).orElse(null);
    }

    public boolean wantsNotifications(Long id) {
        return get(id).wantsNotifications();
    }

    public boolean setNotifications(Long id, boolean enabled) {
        Customer customer = get(id);
        customer.setNotificationsEnabled(enabled);
        repo.save(customer);
        return enabled;
    }

    public void delete(Long id) {
        repo.delete(get(id));
    }

    private String normalize(String email) {
        return email.trim().toLowerCase();
    }
}
