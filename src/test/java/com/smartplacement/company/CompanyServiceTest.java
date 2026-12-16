package com.smartplacement.company;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.smartplacement.user.User;
import com.smartplacement.user.UserRepository;
import com.smartplacement.user.UserRole;
import java.util.List;
import java.util.Optional;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(MockitoExtension.class)
class CompanyServiceTest {

    @Mock
    private CompanyRepository companyRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CompanyService companyService;

    @Test
    void createsCompanyFromRequest() {
        when(companyRepository.save(any(Company.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Company saved = companyService.createCompany(request());

        ArgumentCaptor<Company> companyCaptor = ArgumentCaptor.forClass(Company.class);
        verify(companyRepository).save(companyCaptor.capture());
        assertEquals("Acme", saved.getCompanyName());
        assertEquals("Technology", companyCaptor.getValue().getIndustry());
        assertEquals("https://acme.example", companyCaptor.getValue().getWebsite());
        assertEquals(CompanyCategory.UNKNOWN, companyCaptor.getValue().getCompanyCategory());
    }

    @Test
    void acceptsExplicitCompanyClassificationWithoutInferringOne() {
        when(companyRepository.save(any(Company.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Company saved = companyService.createCompany(new CompanyRequest(
                "Product Company", "Technology", null, null, null, CompanyCategory.PRODUCT_BASED));

        assertEquals(CompanyCategory.PRODUCT_BASED, saved.getCompanyCategory());
    }

    @Test
    void returnsAllCompanies() {
        List<Company> companies = List.of(company());
        when(companyRepository.findAll()).thenReturn(companies);

        assertEquals(companies, companyService.getAllCompanies());
    }

    @Test
    void findsCompanyById() {
        Company company = company();
        when(companyRepository.findById(1L)).thenReturn(Optional.of(company));

        assertEquals(company, companyService.getCompanyById(1L));
    }

    @Test
    void updatesCompanyFields() {
        Company company = company();
        when(companyRepository.findById(1L)).thenReturn(Optional.of(company));
        when(companyRepository.save(company)).thenReturn(company);

        Company updated = companyService.updateCompany(1L, request());

        assertEquals("Acme", updated.getCompanyName());
        assertEquals("Remote", updated.getLocation());
    }

    @Test
    void missingCompanyThrowsNotFoundException() {
        when(companyRepository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(CompanyNotFoundException.class, () -> companyService.getCompanyById(404L));
    }

    @Test
    void deletesExistingCompany() {
        Company company = company();
        when(companyRepository.findById(1L)).thenReturn(Optional.of(company));

        companyService.deleteCompany(1L);

        verify(companyRepository).delete(company);
    }

    @Test
    void assignsCompanyRoleUserToUnownedCompany() {
        Company company = company();
        User user = user(5L, UserRole.COMPANY);
        when(companyRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(company));
        when(userRepository.findById(5L)).thenReturn(Optional.of(user));
        when(companyRepository.findByUser_Id(5L)).thenReturn(Optional.empty());
        when(companyRepository.saveAndFlush(company)).thenReturn(company);

        Company assigned = companyService.assignOwner(1L, 5L);

        assertEquals(user, assigned.getUser());
    }

    @Test
    void rejectsNonCompanyOwner() {
        Company company = company();
        User user = user(5L, UserRole.STUDENT);
        when(companyRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(company));
        when(userRepository.findById(5L)).thenReturn(Optional.of(user));

        assertThrows(InvalidCompanyOwnerException.class, () -> companyService.assignOwner(1L, 5L));
    }

    @Test
    void rejectsUserAlreadyAssignedToAnotherCompany() {
        Company existing = company();
        existing.setId(2L);
        Company target = company();
        User user = user(5L, UserRole.COMPANY);
        when(companyRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(target));
        when(userRepository.findById(5L)).thenReturn(Optional.of(user));
        when(companyRepository.findByUser_Id(5L)).thenReturn(Optional.of(existing));

        assertThrows(
                CompanyOwnershipConflictException.class,
                () -> companyService.assignOwner(1L, 5L));
    }

    @Test
    void doesNotReassignCompanyWithExistingOwner() {
        Company company = company();
        company.setUser(mock(User.class));
        User newOwner = user(5L, UserRole.COMPANY);
        when(companyRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(company));
        when(userRepository.findById(5L)).thenReturn(Optional.of(newOwner));

        assertThrows(
                CompanyOwnershipConflictException.class,
                () -> companyService.assignOwner(1L, 5L));
    }

    @Test
    void concurrentOwnerAssignmentConflictIsReported() {
        Company company = company();
        User user = user(5L, UserRole.COMPANY);
        when(companyRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(company));
        when(userRepository.findById(5L)).thenReturn(Optional.of(user));
        when(companyRepository.findByUser_Id(5L)).thenReturn(Optional.empty());
        ConstraintViolationException uniqueViolation = new ConstraintViolationException(
                "duplicate owner",
                null,
                "uk_companies_user_id");
        when(companyRepository.saveAndFlush(company))
                .thenThrow(new DataIntegrityViolationException("duplicate owner", uniqueViolation));

        assertThrows(
                CompanyOwnershipConflictException.class,
                () -> companyService.assignOwner(1L, 5L));
    }

    private CompanyRequest request() {
        return new CompanyRequest(
                "Acme",
                "Technology",
                "https://acme.example",
                "Remote",
                "Example company"
        );
    }

    private Company company() {
        Company company = new Company();
        company.setId(1L);
        company.setCompanyName("Old Name");
        company.setIndustry("Old Industry");
        return company;
    }

    private User user(Long id, UserRole role) {
        User user = mock(User.class);
        when(user.getRole()).thenReturn(role);
        return user;
    }
}
