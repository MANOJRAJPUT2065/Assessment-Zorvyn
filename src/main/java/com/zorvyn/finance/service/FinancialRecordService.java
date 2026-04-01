package com.zorvyn.finance.service;

import com.zorvyn.finance.domain.FinancialRecord;
import com.zorvyn.finance.domain.RecordType;
import com.zorvyn.finance.domain.User;
import com.zorvyn.finance.dto.FinancialRecordRequest;
import com.zorvyn.finance.dto.FinancialRecordResponse;
import com.zorvyn.finance.dto.FinancialRecordUpdateRequest;
import com.zorvyn.finance.exception.ApiException;
import com.zorvyn.finance.repository.FinancialRecordRepository;
import com.zorvyn.finance.repository.UserRepository;
import com.zorvyn.finance.security.RequestUser;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
/**
 * Owns financial record lifecycle rules such as filtering, validation, persistence, and response mapping.
 */
public class FinancialRecordService {

    private final FinancialRecordRepository financialRecordRepository;
    private final UserRepository userRepository;

    public FinancialRecordService(FinancialRecordRepository financialRecordRepository, UserRepository userRepository) {
        this.financialRecordRepository = financialRecordRepository;
        this.userRepository = userRepository;
    }

    /**
     * Returns records with optional business-facing filters.
     * Sorting is newest-first so the dashboard and operational screens show the latest activity first.
     */
    @Transactional(readOnly = true)
    public List<FinancialRecordResponse> getRecords(
            RecordType type,
            String category,
            LocalDate startDate,
            LocalDate endDate,
            int limit,
            int offset
    ) {
        validateDateRange(startDate, endDate);
        return financialRecordRepository.findAll(
                        buildSpecification(type, category, startDate, endDate),
                        Sort.by(Sort.Direction.DESC, "recordDate", "id")
                )
                .stream()
                .skip(offset)
                .limit(limit)
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public FinancialRecordResponse getRecord(Long id) {
        return toResponse(getEntity(id));
    }

    /**
     * Creates a new financial record and associates it with the acting admin user.
     */
    @Transactional
    public FinancialRecordResponse createRecord(FinancialRecordRequest request, RequestUser actingUser) {
        User user = userRepository.findById(actingUser.id())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Acting user not found."));

        FinancialRecord record = new FinancialRecord();
        record.setAmount(request.amount());
        record.setType(request.type());
        record.setCategory(request.category().trim());
        record.setRecordDate(request.recordDate());
        record.setNotes(request.notes() == null ? "" : request.notes().trim());
        record.setCreatedBy(user);

        return toResponse(financialRecordRepository.save(record));
    }

    /**
     * Applies partial updates to an existing record.
     * Only supplied fields are changed, which keeps PATCH semantics clean.
     */
    @Transactional
    public FinancialRecordResponse updateRecord(Long id, FinancialRecordUpdateRequest request) {
        FinancialRecord record = getEntity(id);

        if (request.amount() != null) {
            record.setAmount(request.amount());
        }
        if (request.type() != null) {
            record.setType(request.type());
        }
        if (request.category() != null && !request.category().isBlank()) {
            record.setCategory(request.category().trim());
        }
        if (request.recordDate() != null) {
            record.setRecordDate(request.recordDate());
        }
        if (request.notes() != null) {
            record.setNotes(request.notes().trim());
        }

        return toResponse(financialRecordRepository.save(record));
    }

    @Transactional
    public void deleteRecord(Long id) {
        financialRecordRepository.delete(getEntity(id));
    }

    /**
     * Supplies the raw entities required by the dashboard service for aggregation logic.
     */
    @Transactional(readOnly = true)
    public List<FinancialRecord> findAllForSummary(LocalDate startDate, LocalDate endDate) {
        validateDateRange(startDate, endDate);
        return financialRecordRepository.findAll(
                buildSpecification(null, null, startDate, endDate),
                Sort.by(Sort.Direction.DESC, "recordDate", "id")
        );
    }

    private FinancialRecord getEntity(Long id) {
        return financialRecordRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Record not found."));
    }

    private void validateDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "startDate cannot be after endDate.");
        }
    }

    private Specification<FinancialRecord> buildSpecification(
            RecordType type,
            String category,
            LocalDate startDate,
            LocalDate endDate
    ) {
        // Build the query dynamically so any combination of filters can be applied from the same endpoint.
        return (root, query, criteriaBuilder) -> {
            var predicate = criteriaBuilder.conjunction();
            if (type != null) {
                predicate = criteriaBuilder.and(predicate, criteriaBuilder.equal(root.get("type"), type));
            }
            if (category != null && !category.isBlank()) {
                predicate = criteriaBuilder.and(
                        predicate,
                        criteriaBuilder.equal(criteriaBuilder.lower(root.get("category")), category.trim().toLowerCase())
                );
            }
            if (startDate != null) {
                predicate = criteriaBuilder.and(
                        predicate,
                        criteriaBuilder.greaterThanOrEqualTo(root.get("recordDate"), startDate)
                );
            }
            if (endDate != null) {
                predicate = criteriaBuilder.and(
                        predicate,
                        criteriaBuilder.lessThanOrEqualTo(root.get("recordDate"), endDate)
                );
            }
            return predicate;
        };
    }

    public FinancialRecordResponse toResponse(FinancialRecord record) {
        return new FinancialRecordResponse(
                record.getId(),
                record.getAmount(),
                record.getType(),
                record.getCategory(),
                record.getRecordDate(),
                record.getNotes(),
                record.getCreatedBy() == null ? null : record.getCreatedBy().getId(),
                record.getCreatedAt(),
                record.getUpdatedAt()
        );
    }
}
