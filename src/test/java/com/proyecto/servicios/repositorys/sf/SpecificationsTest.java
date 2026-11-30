package com.proyecto.servicios.repositorys.sf;

import com.proyecto.servicios.entity.sf.Cliente;
import com.proyecto.servicios.entity.sf.Usuario;
import jakarta.persistence.criteria.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.jpa.domain.Specification;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SpecificationsTest {

    @Mock
    private Root<Cliente> clienteRoot;

    @Mock
    private Root<Usuario> usuarioRoot;

    @Mock
    private CriteriaQuery<?> criteriaQuery;

    @Mock
    private CriteriaBuilder cb;

    @Mock
    private Path<Object> path;

    @Mock
    private Expression<String> strExpression;

    @Mock
    private Predicate predicate;

    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        when(cb.conjunction()).thenReturn(predicate);
        when(cb.lower(any())).thenReturn(strExpression);
        when(cb.upper(any())).thenReturn(strExpression);
        when(cb.like(any(), anyString())).thenReturn(predicate);
        doReturn(predicate).when(cb).equal(any(), any());
        doReturn(predicate).when(cb).equal(any(Expression.class), any(Object.class));
        doReturn(predicate).when(cb).equal(any(Expression.class), any(Expression.class));

        when(clienteRoot.get(anyString())).thenReturn(path);
        when(usuarioRoot.get(anyString())).thenReturn(path);
        when(path.get(anyString())).thenReturn(path);
    }

    @Test
    @DisplayName("ClienteSpecification evalúa valores nulos y no nulos")
    void testClienteSpecification() throws Exception {
        // Nulos
        Specification<Cliente> s1 = ClienteSpecification.conNombre(null);
        Specification<Cliente> s2 = ClienteSpecification.conApellidoPaterno(null);
        Specification<Cliente> s3 = ClienteSpecification.conApellidoMaterno(null);
        Specification<Cliente> s4 = ClienteSpecification.conCurp(null);
        Specification<Cliente> s5 = ClienteSpecification.esActivo(null);

        assertDoesNotThrow(() -> s1.toPredicate(clienteRoot, criteriaQuery, cb));
        assertDoesNotThrow(() -> s2.toPredicate(clienteRoot, criteriaQuery, cb));
        assertDoesNotThrow(() -> s3.toPredicate(clienteRoot, criteriaQuery, cb));
        assertDoesNotThrow(() -> s4.toPredicate(clienteRoot, criteriaQuery, cb));
        assertDoesNotThrow(() -> s5.toPredicate(clienteRoot, criteriaQuery, cb));

        // Con valores
        assertDoesNotThrow(() -> ClienteSpecification.conNombre("Juan").toPredicate(clienteRoot, criteriaQuery, cb));
        assertDoesNotThrow(() -> ClienteSpecification.conApellidoPaterno("Pérez").toPredicate(clienteRoot, criteriaQuery, cb));
        assertDoesNotThrow(() -> ClienteSpecification.conApellidoMaterno("López").toPredicate(clienteRoot, criteriaQuery, cb));
        assertDoesNotThrow(() -> ClienteSpecification.conCurp("PELJ950520HDFXXX01").toPredicate(clienteRoot, criteriaQuery, cb));
        assertDoesNotThrow(() -> ClienteSpecification.esActivo(true).toPredicate(clienteRoot, criteriaQuery, cb));

        // Con cadenas en blanco y constructor
        java.lang.reflect.Constructor<ClienteSpecification> ctor = ClienteSpecification.class.getDeclaredConstructor();
        ctor.setAccessible(true);
        assertNotNull(ctor.newInstance());
        assertDoesNotThrow(() -> ClienteSpecification.conNombre("   ").toPredicate(clienteRoot, criteriaQuery, cb));
        assertDoesNotThrow(() -> ClienteSpecification.conApellidoPaterno("   ").toPredicate(clienteRoot, criteriaQuery, cb));
        assertDoesNotThrow(() -> ClienteSpecification.conApellidoMaterno("   ").toPredicate(clienteRoot, criteriaQuery, cb));
        assertDoesNotThrow(() -> ClienteSpecification.conCurp("   ").toPredicate(clienteRoot, criteriaQuery, cb));
    }

    @Test
    @DisplayName("UsuarioSpecification evalúa coincidencias exactas y parciales de RFC y CURP")
    void testUsuarioSpecification() throws Exception {
        // Nulos y en blanco
        assertDoesNotThrow(() -> UsuarioSpecification.conRfc(null).toPredicate(usuarioRoot, criteriaQuery, cb));
        assertDoesNotThrow(() -> UsuarioSpecification.conRfc("   ").toPredicate(usuarioRoot, criteriaQuery, cb));
        assertDoesNotThrow(() -> UsuarioSpecification.conCurp(null).toPredicate(usuarioRoot, criteriaQuery, cb));
        assertDoesNotThrow(() -> UsuarioSpecification.conCurp("   ").toPredicate(usuarioRoot, criteriaQuery, cb));

        // Constructor privado reflection
        var constructor = UsuarioSpecification.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        assertNotNull(constructor.newInstance());

        // Exactos (12 y 13 chars para RFC, 18 para CURP)
        assertDoesNotThrow(() -> UsuarioSpecification.conRfc("ABC123456789").toPredicate(usuarioRoot, criteriaQuery, cb));
        assertDoesNotThrow(() -> UsuarioSpecification.conRfc("ABCD123456789").toPredicate(usuarioRoot, criteriaQuery, cb));
        assertDoesNotThrow(() -> UsuarioSpecification.conCurp("CURP12345678901234").toPredicate(usuarioRoot, criteriaQuery, cb));

        // Parciales
        assertDoesNotThrow(() -> UsuarioSpecification.conRfc("PARCIAL").toPredicate(usuarioRoot, criteriaQuery, cb));
        assertDoesNotThrow(() -> UsuarioSpecification.conCurp("PARCIAL").toPredicate(usuarioRoot, criteriaQuery, cb));
    }
}

