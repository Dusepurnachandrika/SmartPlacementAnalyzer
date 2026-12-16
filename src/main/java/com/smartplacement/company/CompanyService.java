package com.smartplacement.company;

import com.smartplacement.user.User;
import com.smartplacement.user.UserRepository;
import com.smartplacement.user.UserRole;
import java.util.List;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CompanyService {

    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;

    public CompanyService(CompanyRepository companyRepository, UserRepository userRepository) {
        this.companyRepository = companyRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public Company createCompany(CompanyRequest request) {
        Company company = new Company();
        applyRequest(company, request);
        return companyRepository.save(company);
    }

    @Transactional(readOnly = true)
    public List<Company> getAllCompanies() {
        return companyRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Company getCompanyById(Long id) {
        return companyRepository.findById(id)
                .orElseThrow(() -> new CompanyNotFoundException(id));
    }

    @Transactional
    public Company updateCompany(Long id, CompanyRequest request) {
        Company company = getCompanyById(id);
        applyRequest(company, request);
        return companyRepository.save(company);
    }

    @Transactional
    public void deleteCompany(Long id) {
        companyRepository.delete(getCompanyById(id));
    }

    @Transactional
    public Company assignOwner(Long companyId, Long userId) {
        Company company = companyRepository.findByIdForUpdate(companyId)
                .orElseThrow(() -> new CompanyNotFoundException(companyId));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new CompanyOwnerUserNotFoundException(userId));

        if (user.getRole() != UserRole.COMPANY) {
            throw new InvalidCompanyOwnerException();
        }
        if (company.getUser() != null) {
            throw new CompanyOwnershipConflictException("Company already has an owner");
        }

        companyRepository.findByUser_Id(userId).ifPresent(existingCompany -> {
            if (!existingCompany.getId().equals(companyId)) {
                throw new CompanyOwnershipConflictException("User already owns another company");
            }
        });

        company.setUser(user);
        try {
            return companyRepository.saveAndFlush(company);
        } catch (DataIntegrityViolationException exception) {
            if (isOwnerUniqueConstraintViolation(exception)) {
                throw new CompanyOwnershipConflictException("User already owns another company");
            }
            throw exception;
        }
    }

    private void applyRequest(Company company, CompanyRequest request) {
        company.setCompanyName(request.companyName());
        company.setIndustry(request.industry());
        company.setWebsite(request.website());
        company.setLocation(request.location());
        company.setDescription(request.description());
        company.setCompanyCategory(request.companyCategory());
    }

    private boolean isOwnerUniqueConstraintViolation(Throwable exception) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException violation
                    && "uk_companies_user_id".equalsIgnoreCase(violation.getConstraintName())) {
                return true;
            }
        }
        return false;
    }
}
