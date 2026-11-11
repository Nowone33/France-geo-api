package fr.nowone.francegeoapi.infrastructure.adapters;

import fr.nowone.francegeoapi.domain.model.ImmutableRole;
import fr.nowone.francegeoapi.domain.model.Role;
import fr.nowone.francegeoapi.infrastructure.database.sql.entity.RoleEntity;
import fr.nowone.francegeoapi.infrastructure.database.sql.repository.RoleRepository;
import fr.nowone.francegeoapi.infrastructure.mapper.RoleMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;


import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;



@ExtendWith(MockitoExtension.class)
class RoleAdapterTest {

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private RoleMapper roleMapper;

    @InjectMocks
    private RoleAdapter roleAdapter;

    private RoleEntity roleEntity;
    private Role role;

    @BeforeEach
    void setUp() {

        role = ImmutableRole.builder()
                .id(1L)
                .name("ROLE_TEST")
                .build();

        roleEntity = new RoleEntity();
        roleEntity.setId(1L);
        roleEntity.setName("ROLE_TEST");
    }


    @Test
    @DisplayName("findByName - Should return Role when entity exists")
    void findByName_shouldReturnRole_whenExist(){
        String name = "ROLE_TEST";

        when(roleRepository.findByName(name)).thenReturn(Optional.of(roleEntity));
        when(roleMapper.toDomain(roleEntity)).thenReturn(role);

        Optional<Role> result = roleAdapter.findByName(name);


        assertThat(result).isPresent().contains(role);
        assertEquals(role, result.get());
        verify(roleRepository, times(1)).findByName(name);
        verify(roleMapper, times(1)).toDomain(roleEntity);

    }

    @Test
    @DisplayName("findByName - Should return empty Optional when role does not exist")
    void findById_ShouldReturnEmpty_WhenEntityNotFound() {

        String norole = "No_ROLE";
        when(roleRepository.findByName(norole)).thenReturn(Optional.empty());

        Optional<Role> result = roleAdapter.findByName(norole);

        assertThat(result).isEmpty();
        verify(roleRepository, times(1)).findByName(norole);
        verifyNoInteractions(roleMapper);
    }
}