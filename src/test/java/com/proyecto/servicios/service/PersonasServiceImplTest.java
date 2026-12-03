package com.proyecto.servicios.service;

import com.proyecto.servicios.entity.sf.Personas;
import com.proyecto.servicios.model.EliminaPersonaRequest;
import com.proyecto.servicios.model.GenericResponse;
import com.proyecto.servicios.model.PersonaResponse;
import com.proyecto.servicios.model.PersonasRequest;
import com.proyecto.servicios.repositorys.sf.PersonasRepository;
import com.proyecto.servicios.service.Impl.PersonasServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PersonasServiceImplTest {

    @Mock
    private PersonasRepository personasRepository;

    @InjectMocks
    private PersonasServiceImpl personasService;

    @Test
    @DisplayName("Crear persona exitosamente con datos completos")
    void testCrearPersonaExitoso() {
        PersonasRequest req = new PersonasRequest();
        req.setNombre(" Carlos ");
        req.setApellidoP(" Ramírez ");
        req.setApellidoMaterno(" Sánchez ");

        PersonaResponse resp = personasService.creaPersona(req);

        assertNotNull(resp);
        assertEquals(0, resp.getCodigo());
        assertEquals("Carlos", resp.getNombre());
        assertEquals("Ramírez", resp.getApellidoP());
        assertEquals("Sánchez", resp.getApellidoMaterno());
        verify(personasRepository).save(any(Personas.class));
    }

    @Test
    @DisplayName("Crear persona exitosamente sin apellidos (apellidos nulos)")
    void testCrearPersonaSinApellidos() {
        PersonasRequest req = new PersonasRequest();
        req.setNombre("Carlos");
        req.setApellidoP(null);
        req.setApellidoMaterno(null);

        PersonaResponse resp = personasService.creaPersona(req);

        assertNotNull(resp);
        assertEquals(0, resp.getCodigo());
        assertNull(resp.getApellidoP());
        assertNull(resp.getApellidoMaterno());
    }

    @Test
    @DisplayName("Crear persona falla si el nombre es nulo o vacío")
    void testCrearPersonaNombreInvalido() {
        PersonaResponse respNull = personasService.creaPersona(null);
        assertEquals(1, respNull.getCodigo());

        PersonasRequest reqNombreNull = new PersonasRequest();
        reqNombreNull.setNombre(null);
        assertEquals(1, personasService.creaPersona(reqNombreNull).getCodigo());

        PersonasRequest reqVacio = new PersonasRequest();
        reqVacio.setNombre("   ");
        PersonaResponse respVacio = personasService.creaPersona(reqVacio);
        assertEquals(1, respVacio.getCodigo());
        verifyNoInteractions(personasRepository);
    }

    @Test
    @DisplayName("Actualizar persona exitoso cuando existe en BD")
    void testActualizarPersonaExitoso() {
        PersonasRequest req = new PersonasRequest();
        req.setNombre("Carlos");
        req.setApellidoP("González");
        req.setApellidoMaterno("Hernández");

        Personas personaExistente = new Personas();
        personaExistente.setId(10);
        personaExistente.setNombre("Carlos");

        when(personasRepository.findByNombre("Carlos")).thenReturn(Optional.of(personaExistente));

        GenericResponse resp = personasService.actualizaPersona(req);

        assertNotNull(resp);
        assertEquals(0, resp.getCodigo());
        assertEquals("La persona ha sido actualizada correctamente", resp.getMensaje());
        verify(personasRepository).save(personaExistente);
    }

    @Test
    @DisplayName("Actualizar persona exitoso con apellidos nulos")
    void testActualizarPersonaSinApellidos() {
        PersonasRequest req = new PersonasRequest();
        req.setNombre("Carlos");
        req.setApellidoP(null);
        req.setApellidoMaterno(null);

        Personas personaExistente = new Personas();
        personaExistente.setId(10);
        personaExistente.setNombre("Carlos");

        when(personasRepository.findByNombre("Carlos")).thenReturn(Optional.of(personaExistente));

        GenericResponse resp = personasService.actualizaPersona(req);

        assertEquals(0, resp.getCodigo());
        assertNull(personaExistente.getApellidoP());
        assertNull(personaExistente.getApellidoMaterno());
    }

    @Test
    @DisplayName("Actualizar persona falla si el nombre es nulo o vacío")
    void testActualizarPersonaNombreInvalido() {
        GenericResponse resp = personasService.actualizaPersona(null);
        assertEquals(1, resp.getCodigo());

        PersonasRequest reqNull = new PersonasRequest();
        reqNull.setNombre(null);
        assertEquals(1, personasService.actualizaPersona(reqNull).getCodigo());

        PersonasRequest req = new PersonasRequest();
        req.setNombre("");
        GenericResponse respVacio = personasService.actualizaPersona(req);
        assertEquals(1, respVacio.getCodigo());
    }

    @Test
    @DisplayName("Actualizar persona falla si no existe en BD")
    void testActualizarPersonaNoExiste() {
        PersonasRequest req = new PersonasRequest();
        req.setNombre("Inexistente");
        when(personasRepository.findByNombre("Inexistente")).thenReturn(Optional.empty());

        GenericResponse resp = personasService.actualizaPersona(req);

        assertEquals(1, resp.getCodigo());
        assertEquals("La persona no existe", resp.getMensaje());
    }

    @Test
    @DisplayName("Eliminar persona exitoso cuando existe en BD")
    void testEliminarPersonaExitoso() {
        EliminaPersonaRequest req = new EliminaPersonaRequest();
        req.setNombre("Carlos");

        Personas personaExistente = new Personas();
        personaExistente.setId(10);
        personaExistente.setNombre("Carlos");

        when(personasRepository.findByNombre("Carlos")).thenReturn(Optional.of(personaExistente));

        GenericResponse resp = personasService.eliminaPersona(req);

        assertEquals(0, resp.getCodigo());
        assertEquals("La persona ha sido eliminada correctamente", resp.getMensaje());
        verify(personasRepository).delete(personaExistente);
    }

    @Test
    @DisplayName("Eliminar persona falla si el nombre es nulo o vacío")
    void testEliminarPersonaNombreInvalido() {
        GenericResponse resp = personasService.eliminaPersona(null);
        assertEquals(1, resp.getCodigo());

        EliminaPersonaRequest reqNull = new EliminaPersonaRequest();
        reqNull.setNombre(null);
        assertEquals(1, personasService.eliminaPersona(reqNull).getCodigo());

        EliminaPersonaRequest req = new EliminaPersonaRequest();
        req.setNombre(" ");
        GenericResponse respVacio = personasService.eliminaPersona(req);
        assertEquals(1, respVacio.getCodigo());
    }

    @Test
    @DisplayName("Eliminar persona falla si no existe en BD")
    void testEliminarPersonaNoExiste() {
        EliminaPersonaRequest req = new EliminaPersonaRequest();
        req.setNombre("Desconocido");
        when(personasRepository.findByNombre("Desconocido")).thenReturn(Optional.empty());

        GenericResponse resp = personasService.eliminaPersona(req);

        assertEquals(1, resp.getCodigo());
        assertEquals("La persona no existe", resp.getMensaje());
    }
}

