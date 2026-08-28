package com.booking.service;

import com.booking.dto.ReservationRequest;
import com.booking.dto.ReservationResponse;
import com.booking.dto.ReservationStatusUpdateRequest;
import com.booking.entity.Reservation;
import com.booking.entity.Resource;
import com.booking.entity.User;
import com.booking.enums.ReservationStatus;
import com.booking.exception.AccessDeniedException;
import com.booking.exception.ReservationConflictException;
import com.booking.exception.ResourceNotFoundException;
import com.booking.repository.ReservationRepository;
import com.booking.security.CurrentUser;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final ResourceService resourceService;
    private final CurrentUser currentUser;

    public ReservationService(ReservationRepository reservationRepository,
                              ResourceService resourceService,
                              CurrentUser currentUser) {
        this.reservationRepository = reservationRepository;
        this.resourceService = resourceService;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public Page<ReservationResponse> getReservations(int page, int size, String sortBy, String sortDir,
                                                     String status, BigDecimal minPrice, BigDecimal maxPrice) {
        User current = currentUser.get();
        Specification<Reservation> spec = buildSpecification(current, status, minPrice, maxPrice);
        Sort sort = resolveSort(sortBy, sortDir);
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(size, 200), sort);
        return reservationRepository.findAll(spec, pageable).map(ReservationResponse::from);
    }

    @Transactional(readOnly = true)
    public ReservationResponse getById(Long id) {
        Reservation reservation = findEntity(id);
        enforceAccess(reservation);
        return ReservationResponse.from(reservation);
    }

    @Transactional
    public ReservationResponse create(ReservationRequest request) {
        User current = currentUser.get();
        Resource resource = resourceService.findEntity(request.resourceId());

        if (!resource.isAvailable()) {
            throw new ReservationConflictException("Resource is currently unavailable for booking");
        }

        LocalDateTime startTime = request.startTime();
        LocalDateTime endTime = request.endTime();

        validateTimeRange(startTime, endTime);
        checkOverlap(resource.getId(), startTime, endTime);

        BigDecimal price = calculatePrice(resource.getPricePerHour(), startTime, endTime);

        Reservation reservation = new Reservation(
                current,
                resource,
                startTime,
                endTime,
                ReservationStatus.PENDING,
                price,
                request.notes()
        );
        return ReservationResponse.from(reservationRepository.save(reservation));
    }

    @Transactional
    public ReservationResponse cancel(Long id) {
        Reservation reservation = findEntity(id);
        enforceAccess(reservation);

        if (reservation.getStatus() == ReservationStatus.CANCELLED) {
            throw new ReservationConflictException("Reservation is already cancelled");
        }
        if (reservation.getStatus() == ReservationStatus.CONFIRMED) {
            reservation.setStatus(ReservationStatus.CANCELLED);
        } else {
            reservation.setStatus(ReservationStatus.CANCELLED);
        }
        return ReservationResponse.from(reservationRepository.save(reservation));
    }

    @Transactional
    public ReservationResponse updateStatus(Long id, ReservationStatusUpdateRequest request) {
        Reservation reservation = findEntity(id);
        ReservationStatus newStatus = ReservationStatus.fromString(request.status());
        reservation.setStatus(newStatus);
        return ReservationResponse.from(reservationRepository.save(reservation));
    }

    @Transactional
    public void delete(Long id) {
        Reservation reservation = findEntity(id);
        reservationRepository.delete(reservation);
    }

    private Specification<Reservation> buildSpecification(User currentUser, String status,
                                                          BigDecimal minPrice, BigDecimal maxPrice) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (currentUser.getRole() != com.booking.enums.Role.ADMIN) {
                predicates.add(cb.equal(root.get("user").get("id"), currentUser.getId()));
            }

            if (status != null && !status.isBlank()) {
                ReservationStatus reservationStatus = ReservationStatus.fromString(status);
                predicates.add(cb.equal(root.get("status"), reservationStatus));
            }
            if (minPrice != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("price"), minPrice));
            }
            if (maxPrice != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("price"), maxPrice));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private void enforceAccess(Reservation reservation) {
        User current = currentUser.get();
        if (current.getRole() != com.booking.enums.Role.ADMIN
                && !reservation.getUser().getId().equals(current.getId())) {
            throw new AccessDeniedException("You can only access your own reservations");
        }
    }

    private void validateTimeRange(LocalDateTime startTime, LocalDateTime endTime) {
        if (endTime == null || !endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("End time must be after start time");
        }
        if (startTime.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Start time must be in the future");
        }
    }

    private void checkOverlap(Long resourceId, LocalDateTime startTime, LocalDateTime endTime) {
        List<Reservation> overlapping = reservationRepository.findOverlapping(resourceId, startTime, endTime);
        if (!overlapping.isEmpty()) {
            throw new ReservationConflictException("Resource is already reserved for the requested time range");
        }
    }

    private BigDecimal calculatePrice(BigDecimal pricePerHour, LocalDateTime startTime, LocalDateTime endTime) {
        long minutes = Duration.between(startTime, endTime).toMinutes();
        BigDecimal hours = BigDecimal.valueOf(minutes).divide(BigDecimal.valueOf(60), 4, RoundingMode.HALF_UP);
        return pricePerHour.multiply(hours).setScale(2, RoundingMode.HALF_UP);
    }

    private Reservation findEntity(Long id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found with id: " + id));
    }

    private Sort resolveSort(String sortBy, String sortDir) {
        String field = (sortBy == null || sortBy.isBlank()) ? "createdAt" : sortBy;
        String direction = (sortDir == null || sortDir.isBlank()) ? "asc" : sortDir;
        Sort.Direction dir = direction.equalsIgnoreCase("desc") ? Sort.Direction.DESC : Sort.Direction.ASC;
        return Sort.by(dir, field);
    }
}
