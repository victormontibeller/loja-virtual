package com.loja.virtual.service;

import com.loja.virtual.dto.*;
import com.loja.virtual.exception.EntityNotFoundException;
import com.loja.virtual.mapper.LojaMapper;
import com.loja.virtual.model.*;
import com.loja.virtual.model.enums.*;
import com.loja.virtual.repository.*;
import jakarta.validation.Valid;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

@Service
@Validated
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ContaService {
  private final AcessoService acesso;
  private final ClienteRepository clientes;
  private final EnderecoRepository enderecos;

  public Cliente cliente() {
    return clientes
        .findById(acesso.clienteId())
        .filter(c -> c.getStatus() == Status.ATIVO)
        .orElseThrow(EntityNotFoundException::new);
  }

  public PerfilView perfil() {
    return LojaMapper.perfil(cliente());
  }

  @Transactional
  public PerfilView atualizar(@Valid PerfilInput d) {
    var c = bloquearCliente();
    c.setNome(d.nome());
    return salvarContato(c, d.cpf(), d.telefone());
  }

  @Transactional
  public PerfilView atualizarDadosCompra(@Valid DadosCompraInput d) {
    return salvarContato(bloquearCliente(), d.cpf(), d.telefone());
  }

  private Cliente bloquearCliente() {
    return clientes.bloquear(acesso.clienteId()).orElseThrow(EntityNotFoundException::new);
  }

  private PerfilView salvarContato(Cliente c, String cpf, String telefone) {
    c.setCpfCnpj(cpf == null || cpf.isBlank() ? null : cpf.replace(".", "").replace("-", ""));
    c.setTelefone(telefone);
    return LojaMapper.perfil(clientes.saveAndFlush(c));
  }

  public List<EnderecoView> enderecos() {
    return enderecos.findAllByClienteIdOrderById(cliente().getId()).stream()
        .map(LojaMapper::endereco)
        .toList();
  }

  public Endereco endereco(Long id) {
    return enderecos
        .findByIdAndClienteId(id, cliente().getId())
        .filter(e -> e.getStatus() == Status.ATIVO)
        .orElseThrow(EntityNotFoundException::new);
  }

  @Transactional
  public EnderecoView salvar(Long id, EnderecoInput d) {
    var c = clientes.bloquear(acesso.clienteId()).orElseThrow(EntityNotFoundException::new);
    var e = id == null ? new Endereco() : endereco(id);
    LojaMapper.endereco(e, d);
    e.setCliente(c);
    e.setTipo(TipoEndereco.ENTREGA);
    e.setStatus(Status.ATIVO);
    return LojaMapper.endereco(enderecos.save(e));
  }

  @Transactional
  public void excluir(Long id) {
    clientes.bloquear(acesso.clienteId()).orElseThrow(EntityNotFoundException::new);
    enderecos.delete(endereco(id));
  }
}
