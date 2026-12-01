package com.example.bookingsystem.resource.services.resource;

import com.example.bookingsystem.common.exception.ResourceNotFoundException;
import com.example.bookingsystem.resource.dtos.resource.ResourceRequestDTO;
import com.example.bookingsystem.resource.dtos.resource.ResourceResponseDTO;
import com.example.bookingsystem.resource.entities.resource.Resource;
import com.example.bookingsystem.resource.enums.ResourceType;
import com.example.bookingsystem.resource.repositories.resource.ResourceRepository;
import com.example.bookingsystem.resource.services.auth.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ResourceService {
    private final CurrentUser currentUser;

    private final ResourceRepository repository;

    @Transactional
    public ResourceResponseDTO create(ResourceRequestDTO request){
        Resource resource = new Resource();
        resource.setOrganizationId(currentUser.organizationId());
        apply(resource, request);
        Resource saved = repository.save(resource);
        return ResourceResponseDTO.from(saved);
    }

    @Transactional(readOnly = true)
    public List<ResourceResponseDTO> findAll(ResourceType type){
        List<Resource> resources = (type == null)
        ? repository.findByOrganizationIdOrderByNameAsc(currentUser.organizationId())
        : repository.findByOrganizationIdAndTypeOrderByNameAsc(currentUser.organizationId(), type);
        return resources.stream().map(ResourceResponseDTO::from).toList();
    }

    @Transactional(readOnly = true)
    public ResourceResponseDTO findById(Long id){
        return ResourceResponseDTO.from(getOrThrow(id));
    }

    @Transactional
    public ResourceResponseDTO update(Long id, ResourceRequestDTO request) {
        Resource resource = getOrThrow(id);
        apply(resource, request);
        return ResourceResponseDTO.from(resource);
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(getOrThrow(id));
    }

    private Resource getOrThrow(Long id){
        return repository.findByIdAndOrganizationId(id, currentUser.organizationId())
                .orElseThrow(() -> new ResourceNotFoundException("Resource " + id + " not found"));
    }

    private void apply(Resource resource, ResourceRequestDTO request){
        resource.setName(request.name());
        resource.setType(request.type());
        resource.setDescription(request.description());
        resource.setCapacity(request.capacity());
    }


}
