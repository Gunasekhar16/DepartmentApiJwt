package com.gunasekhar.departmentapi.department;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import com.gunasekhar.departmentapi.department.dto.DepartmentRequest;
import com.gunasekhar.departmentapi.exception.ConflictException;
import com.gunasekhar.departmentapi.exception.InvalidRequestException;
import com.gunasekhar.departmentapi.exception.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class DepartmentServiceTest {

    @Mock
    private DepartmentRepository departments;

    @InjectMocks
    private DepartmentService service;

    @Test
    void createNormalizesAndPersistsADepartment() {
        when(departments.existsByCode("ENG")).thenReturn(false);
        when(departments.save(any(Department.class))).thenAnswer(invocation -> {
            Department department = invocation.getArgument(0);
            department.setId(4L);
            return department;
        });

        var response = service.create(new DepartmentRequest("  Engineering  ", " Austin ", "eng"));

        assertThat(response.id()).isEqualTo(4L);
        assertThat(response.name()).isEqualTo("Engineering");
        assertThat(response.address()).isEqualTo("Austin");
        assertThat(response.code()).isEqualTo("ENG");
    }

    @Test
    void createRejectsADuplicateCode() {
        when(departments.existsByCode("ENG")).thenReturn(true);

        assertThatThrownBy(() -> service.create(new DepartmentRequest("Engineering", "Austin", "ENG")))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Department code is already in use");
        verify(departments, never()).save(any());
    }

    @Test
    void getByIdReturnsTheDepartment() {
        Department department = new Department("Engineering", "Austin", "ENG");
        department.setId(4L);
        when(departments.findById(4L)).thenReturn(Optional.of(department));

        assertThat(service.getById(4L).code()).isEqualTo("ENG");
    }

    @Test
    void getByIdThrowsWhenMissing() {
        when(departments.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(9L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Department 9 was not found");
    }

    @Test
    void listReturnsAPage() {
        Department department = new Department("Engineering", "Austin", "ENG");
        department.setId(4L);
        when(departments.findAll(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(department)));

        var page = service.list(0, 20, "name", "asc");

        assertThat(page.content()).hasSize(1);
        assertThat(page.page()).isZero();
        assertThat(page.totalElements()).isEqualTo(1);
        assertThat(page.content().get(0).code()).isEqualTo("ENG");
    }

    @Test
    void listRejectsUnknownSortBeforeQuerying() {
        assertThatThrownBy(() -> service.list(0, 20, "password", "asc"))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("Sort must be one of: address, code, id, name");
        verifyNoInteractions(departments);
    }

    @Test
    void listRejectsBadPagingAndDirection() {
        assertThatThrownBy(() -> service.list(-1, 20, "name", "asc"))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> service.list(0, 0, "name", "asc"))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> service.list(0, 101, "name", "asc"))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> service.list(0, 20, "name", "sideways"))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("Direction must be asc or desc");
        verifyNoInteractions(departments);
    }

    @Test
    void updateReplacesFieldsAndKeepsTheSameId() {
        Department existing = new Department("Engineering", "Austin", "ENG");
        existing.setId(4L);
        when(departments.findById(4L)).thenReturn(Optional.of(existing));
        when(departments.existsByCodeAndIdNot("HR", 4L)).thenReturn(false);
        when(departments.save(existing)).thenReturn(existing);

        var response = service.update(4L, new DepartmentRequest("People", "Remote", "hr"));

        assertThat(response.id()).isEqualTo(4L);
        assertThat(response.name()).isEqualTo("People");
        assertThat(response.address()).isEqualTo("Remote");
        assertThat(response.code()).isEqualTo("HR");
    }

    @Test
    void updateRejectsACodeOwnedByAnotherDepartment() {
        Department existing = new Department("Engineering", "Austin", "ENG");
        existing.setId(4L);
        when(departments.findById(4L)).thenReturn(Optional.of(existing));
        when(departments.existsByCodeAndIdNot("HR", 4L)).thenReturn(true);

        assertThatThrownBy(() -> service.update(4L, new DepartmentRequest("People", "Remote", "HR")))
                .isInstanceOf(ConflictException.class);
        verify(departments, never()).save(any());
    }

    @Test
    void updateThrowsWhenMissing() {
        when(departments.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(9L, new DepartmentRequest("People", "Remote", "HR")))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteRemovesAnExistingDepartment() {
        when(departments.existsById(4L)).thenReturn(true);

        service.delete(4L);

        ArgumentCaptor<Long> id = ArgumentCaptor.forClass(Long.class);
        verify(departments).deleteById(id.capture());
        assertThat(id.getValue()).isEqualTo(4L);
    }

    @Test
    void deleteThrowsWhenMissing() {
        when(departments.existsById(9L)).thenReturn(false);

        assertThatThrownBy(() -> service.delete(9L)).isInstanceOf(ResourceNotFoundException.class);
        verify(departments, never()).deleteById(any());
    }
}
