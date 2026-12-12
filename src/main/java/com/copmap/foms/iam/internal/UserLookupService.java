package com.copmap.foms.iam.internal;

import com.copmap.foms.iam.UserLookupPort;
import com.copmap.foms.iam.UserSummary;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Service
class UserLookupService implements UserLookupPort {

    private final UserRepository userRepository;
    private final ServiceZoneRepository zoneRepository;
    private final TeamDepartmentRepository departmentRepository;

    UserLookupService(
            UserRepository userRepository,
            ServiceZoneRepository zoneRepository,
            TeamDepartmentRepository departmentRepository
    ) {
        this.userRepository = userRepository;
        this.zoneRepository = zoneRepository;
        this.departmentRepository = departmentRepository;
    }

    @Override
    public Optional<UserSummary> findById(UUID userId) {
        return userRepository.findById(userId)
                .map(u -> new UserSummary(
                        u.getId(),
                        u.getEmail(),
                        u.getFullName(),
                        u.getRole(),
                        u.getDepartmentId(),
                        u.getPrimaryZoneId(),
                        u.isActive()
                ));
    }

    @Override
    public boolean zoneExists(UUID zoneId) {
        return zoneRepository.existsById(zoneId);
    }

    @Override
    public boolean departmentExists(UUID departmentId) {
        return departmentRepository.existsById(departmentId);
    }
}
