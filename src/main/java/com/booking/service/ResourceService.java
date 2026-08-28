package com.booking.service;

import com.booking.dto.ResourceRequest;
import com.booking.dto.ResourceResponse;
import com.booking.entity.Resource;
import com.booking.exception.ResourceNotFoundException;
import com.booking.repository.ResourceRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class ResourceService {

    private final ResourceRepository resourceRepository;

    public ResourceService(ResourceRepository resourceRepository) {
        this.resourceRepository = resourceRepository;
    }

    @Transactional(readOnly = true)
    public Page<ResourceResponse> getAll(int page, int size, String sortBy, String sortDir) {
        Sort sort = resolveSort(sortBy, sortDir);
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(size, 200), sort);
        return resourceRepository.findAll(pageable).map(ResourceResponse::from);
    }

    @Transactional(readOnly = true)
    public ResourceResponse getById(Long id) {
        return ResourceResponse.from(findEntity(id));
    }

    @Transactional
    public ResourceResponse create(ResourceRequest request) {
        validatePrice(request.pricePerHour());
        Resource resource = new Resource(
                request.name(),
                request.description(),
                request.type(),
                request.pricePerHour(),
                request.available() == null || request.available(),
                request.maxCapacity()
        );
        return ResourceResponse.from(resourceRepository.save(resource));
    }

    @Transactional
    public ResourceResponse update(Long id, ResourceRequest request) {
        Resource resource = findEntity(id);
        validatePrice(request.pricePerHour());
        resource.setName(request.name());
        resource.setDescription(request.description());
        resource.setType(request.type());
        resource.setPricePerHour(request.pricePerHour());
        if (request.available() != null) {
            resource.setAvailable(request.available());
        }
        resource.setMaxCapacity(request.maxCapacity());
        return ResourceResponse.from(resourceRepository.save(resource));
    }

    @Transactional
    public void delete(Long id) {
        Resource resource = findEntity(id);
        resourceRepository.delete(resource);
    }

    public Resource findEntity(Long id) {
        return resourceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Resource not found with id: " + id));
    }

    private void validatePrice(BigDecimal price) {
        if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Price per hour must be greater than zero");
        }
    }

    private Sort resolveSort(String sortBy, String sortDir) {
        String field = (sortBy == null || sortBy.isBlank()) ? "id" : sortBy;
        String direction = (sortDir == null || sortDir.isBlank()) ? "asc" : sortDir;
        Sort.Direction dir = direction.equalsIgnoreCase("desc") ? Sort.Direction.DESC : Sort.Direction.ASC;
        return Sort.by(dir, field);
    }
}
