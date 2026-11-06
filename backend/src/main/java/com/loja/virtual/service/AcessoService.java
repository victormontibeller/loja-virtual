package com.loja.virtual.service;

import com.loja.virtual.model.Usuario;
import com.loja.virtual.model.enums.Role;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class AcessoService {
  public Usuario usuario() {
    var a = SecurityContextHolder.getContext().getAuthentication();
    if (a == null || !(a.getPrincipal() instanceof Usuario u))
      throw new AccessDeniedException("Acesso negado.");
    return u;
  }

  public void admin() {
    if (usuario().getRole() != Role.ADMIN) throw new AccessDeniedException("Acesso negado.");
  }

  public Long clienteId() {
    var c = usuario().getCliente();
    if (c == null) throw new AccessDeniedException("Conta sem cliente.");
    return c.getId();
  }
}
