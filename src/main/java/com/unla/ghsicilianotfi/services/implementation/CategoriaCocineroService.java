package com.unla.ghsicilianotfi.services.implementation;

import com.unla.ghsicilianotfi.dtos.CategoriaCocineroDTO;
import com.unla.ghsicilianotfi.entities.CategoriaCocinero;
import com.unla.ghsicilianotfi.repositories.ICategoriaCocineroRepository;
import com.unla.ghsicilianotfi.services.ICategoriaCocineroService;
import com.unla.ghsicilianotfi.repositories.ICocineroRepository;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service("categoriaCocineroService")
public class CategoriaCocineroService implements ICategoriaCocineroService {

    private final ICategoriaCocineroRepository categoriaCocineroRepository;
    private final ICocineroRepository cocineroRepository;
    private final ModelMapper modelMapper;

    public CategoriaCocineroService(ICategoriaCocineroRepository categoriaCocineroRepository,
                                    ICocineroRepository cocineroRepository,
                                    ModelMapper modelMapper) {
        this.categoriaCocineroRepository = categoriaCocineroRepository;
        this.cocineroRepository = cocineroRepository;
        this.modelMapper = modelMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoriaCocineroDTO> getAll() {
        return categoriaCocineroRepository.findAll()
                .stream()
                .map(cat -> modelMapper.map(cat, CategoriaCocineroDTO.class))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CategoriaCocineroDTO> findById(Long id) {
        return categoriaCocineroRepository.findById(id)
                .map(cat -> modelMapper.map(cat, CategoriaCocineroDTO.class));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CategoriaCocineroDTO> findByNombre(String nombre) {
        return categoriaCocineroRepository.findByNombreIgnoreCase(nombre)
                .map(cat -> modelMapper.map(cat, CategoriaCocineroDTO.class));
    }

    @Override
    @Transactional
    public CategoriaCocineroDTO insertOrUpdate(CategoriaCocineroDTO categoriaCocineroDTO) {
        if (categoriaCocineroDTO == null || categoriaCocineroDTO.getNombre() == null || categoriaCocineroDTO.getNombre().isBlank()) {
            throw new IllegalArgumentException("El nombre de la categoría no puede estar vacío");
        }

        String nombreLimpio = categoriaCocineroDTO.getNombre().trim();

        CategoriaCocinero categoria;
        if (categoriaCocineroDTO.getIdCategoria() != null) {
            categoria = categoriaCocineroRepository.findById(categoriaCocineroDTO.getIdCategoria())
                    .orElseThrow(() -> new IllegalArgumentException("No existe categoría con id: " + categoriaCocineroDTO.getIdCategoria()));

            if (!categoria.getNombre().equalsIgnoreCase(nombreLimpio) &&
                    categoriaCocineroRepository.existsByNombreIgnoreCase(nombreLimpio)) {
                throw new IllegalArgumentException("Ya existe una categoría con el nombre: " + nombreLimpio);
            }
            categoria.setNombre(nombreLimpio);
        } else {
            if (categoriaCocineroRepository.existsByNombreIgnoreCase(nombreLimpio)) {
                throw new IllegalArgumentException("Ya existe una categoría con el nombre: " + nombreLimpio);
            }
            categoria = new CategoriaCocinero(nombreLimpio);
        }

        CategoriaCocinero guardada = categoriaCocineroRepository.save(categoria);
        return modelMapper.map(guardada, CategoriaCocineroDTO.class);
    }

    @Override
    @Transactional
    public boolean remove(Long id) {
        if (!categoriaCocineroRepository.existsById(id)) {
            return false;
        }
        if (!cocineroRepository.findByCategoria_IdCategoria(id).isEmpty()) {
            throw new IllegalArgumentException("No se puede eliminar la categoría porque tiene cocineros asociados");
        }
        categoriaCocineroRepository.deleteById(id);
        return true;
    }
}

