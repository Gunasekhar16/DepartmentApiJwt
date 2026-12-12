package com.gunasekhar.departmentapi.department;

import java.util.Locale;
import java.util.Set;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gunasekhar.departmentapi.common.PageResponse;
import com.gunasekhar.departmentapi.department.dto.DepartmentRequest;
import com.gunasekhar.departmentapi.department.dto.DepartmentResponse;
import com.gunasekhar.departmentapi.exception.ConflictException;
import com.gunasekhar.departmentapi.exception.InvalidRequestException;
import com.gunasekhar.departmentapi.exception.ResourceNotFoundException;

@Service
@Transactional
public class DepartmentService {

    private static final Set<String> SORT_FIELDS = Set.of("address", "code", "id", "name");

    private final DepartmentRepository departments;

    public DepartmentService(DepartmentRepository departments) {
        this.departments = departments;
    }

    public DepartmentResponse create(DepartmentRequest request) {
        String code = normalizeCode(request.code());
        if (departments.existsByCode(code)) {
            throw new ConflictException("Department code is already in use");
        }
        Department saved = departments.save(new Department(normalizeText(request.name()), normalizeText(request.address()), code));
        return DepartmentResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public DepartmentResponse getById(Long id) {
        return DepartmentResponse.from(find(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<DepartmentResponse> list(int page, int size, String sort, String direction) {
        if (page < 0) {
            throw new InvalidRequestException("Page must be zero or greater");
        }
        if (size < 1 || size > 100) {
            throw new InvalidRequestException("Size must be between 1 and 100");
        }
        if (!SORT_FIELDS.contains(sort)) {
            throw new InvalidRequestException("Sort must be one of: address, code, id, name");
        }
        if (!"asc".equalsIgnoreCase(direction) && !"desc".equalsIgnoreCase(direction)) {
            throw new InvalidRequestException("Direction must be asc or desc");
        }

        Sort.Direction sortDirection = Sort.Direction.fromString(direction);
        var result = departments.findAll(PageRequest.of(page, size, Sort.by(sortDirection, sort)));
        return PageResponse.from(result.map(DepartmentResponse::from));
    }

    public DepartmentResponse update(Long id, DepartmentRequest request) {
        Department department = find(id);
        String code = normalizeCode(request.code());
        if (departments.existsByCodeAndIdNot(code, id)) {
            throw new ConflictException("Department code is already in use");
        }
        department.change(normalizeText(request.name()), normalizeText(request.address()), code);
        return DepartmentResponse.from(departments.save(department));
    }

    public void delete(Long id) {
        if (!departments.existsById(id)) {
            throw new ResourceNotFoundException("Department " + id + " was not found");
        }
        departments.deleteById(id);
    }

    private Department find(Long id) {
        return departments.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department " + id + " was not found"));
    }

    private static String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }

    private static String normalizeText(String value) {
        return value.trim();
    }
}
