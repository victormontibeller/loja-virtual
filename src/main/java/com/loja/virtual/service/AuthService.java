package com.loja.virtual.service;

import com.loja.virtual.dto.LoginDTO;
import com.loja.virtual.dto.RegisterDTO;
import com.loja.virtual.dto.TokenDTO;
import com.loja.virtual.exception.EntityDuplicatedException;
import com.loja.virtual.model.Cliente;
import com.loja.virtual.model.Usuario;
import com.loja.virtual.model.enums.Role;
import com.loja.virtual.repository.ClienteRepository;
import com.loja.virtual.repository.UsuarioRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final ClienteRepository clienteRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    @Transactional
    public TokenDTO register(RegisterDTO dto) {
        if (usuarioRepository.existsByUsername(dto.username())) {
            throw new EntityDuplicatedException("Username já cadastrado: " + dto.username());
        }

        Cliente cliente = null;
        if (dto.clienteId() != null) {
            cliente = clienteRepository.findById(dto.clienteId())
                    .orElseThrow(() -> new EntityNotFoundException(
                            "Cliente não encontrado com o ID: " + dto.clienteId()));

            if (usuarioRepository.findByClienteId(dto.clienteId()).isPresent()) {
                throw new EntityDuplicatedException(
                        "Este cliente já possui uma conta de usuário vinculada.");
            }
        }

        Usuario usuario = Usuario.builder()
                .username(dto.username())
                .password(passwordEncoder.encode(dto.password()))
                .role(Role.USER)
                .cliente(cliente)
                .build();

        usuarioRepository.save(usuario);

        String token = jwtService.generateToken(usuario);
        Long clienteId = cliente != null ? cliente.getId() : null;
        return new TokenDTO(token, jwtService.getExpiration(), usuario.getRole().name(), clienteId);
    }

    public TokenDTO login(LoginDTO dto) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(dto.username(), dto.password())
        );

        Usuario usuario = usuarioRepository.findByUsername(dto.username())
                .orElseThrow();

        String token = jwtService.generateToken(usuario);
        Long clienteId = usuario.getCliente() != null ? usuario.getCliente().getId() : null;
        return new TokenDTO(token, jwtService.getExpiration(), usuario.getRole().name(), clienteId);
    }
}
