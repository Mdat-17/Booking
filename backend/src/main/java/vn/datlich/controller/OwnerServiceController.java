package vn.datlich.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.datlich.dto.ServiceDtos.*;
import vn.datlich.service.ServiceCatalogService;

import java.util.List;

@RestController
@RequestMapping("/api/owner/services")
public class OwnerServiceController {

    private final ServiceCatalogService serviceCatalogService;

    public OwnerServiceController(ServiceCatalogService serviceCatalogService) {
        this.serviceCatalogService = serviceCatalogService;
    }

    @GetMapping
    public List<ServiceResponse> list() {
        return serviceCatalogService.listOwnerServices();
    }

    @PostMapping
    public ResponseEntity<ServiceResponse> create(@Valid @RequestBody ServiceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(serviceCatalogService.create(request));
    }

    @PutMapping("/{id}")
    public ServiceResponse update(@PathVariable Long id, @Valid @RequestBody ServiceRequest request) {
        return serviceCatalogService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public DeleteServiceResponse delete(@PathVariable Long id) {
        return serviceCatalogService.delete(id);
    }
}
