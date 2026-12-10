package com.example.eixo.usuarios.service;

import com.example.eixo.excecao.excecoespersonalizadas.RecursoNaoEncontrado;
import com.example.eixo.excecao.excecoespersonalizadas.CredenciaisInvalidas;
import com.example.eixo.excecao.excecoespersonalizadas.UsuarioInativo;
import com.example.eixo.oficina.model.Oficina;
import com.example.eixo.oficina.service.OficinaService;
import com.example.eixo.usuarios.api.dto.*;
import com.example.eixo.excecao.excecoespersonalizadas.RegistroDuplicado;
import com.example.eixo.usuarios.mapper.UsuarioMapper;
import com.example.eixo.usuarios.model.UsuarioStatus;
import com.example.eixo.usuarios.model.Usuario;
import com.example.eixo.usuarios.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import com.example.eixo.seguranca.LimitarTentativaLogin;
import com.example.eixo.seguranca.TokenService;
import java.util.Locale;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioMapper usuarioMapper;
    private final UsuarioRepository usuarioRepository;
    private final OficinaService oficinaService;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final LimitarTentativaLogin limitadorTentativas;

    public Usuario buscarEntidade(Long id, Long oficinaId){
        return usuarioRepository.findByIdUsuarioAndOficina_OficinaId(id, oficinaId).orElseThrow(() -> new RecursoNaoEncontrado("Usuário com Id: " + id + " não encontrado"));
    }

    public List<UsuarioResponse> listar(Long oficinaId){
        List<Usuario> listUsuario = usuarioRepository.findAllByOficina_oficinaId(oficinaId);
        List<UsuarioResponse> usuarioResponseList = new ArrayList<>();

        for(Usuario usuario : listUsuario){
            UsuarioResponse usuarioResponse = usuarioMapper.paraResposta(usuario);
            usuarioResponseList.add(usuarioResponse);
        }

        return usuarioResponseList;
    }

    public LoginResponse login(LoginRequest loginRequest, String ip) {
        String chaveEmail = "email:" + loginRequest.email().trim().toLowerCase(Locale.ROOT);
        String chaveIp = "ip:" + ip;
        limitadorTentativas.verificar(chaveEmail, 5);
        limitadorTentativas.verificar(chaveIp, 20);

        Usuario usuario = usuarioRepository.findByEmail(loginRequest.email()).orElse(null);
        if (usuario == null || !senhaConfere(loginRequest.senha(), usuario.getSenha())) {
            limitadorTentativas.registrarFalha(chaveEmail);
            limitadorTentativas.registrarFalha(chaveIp);
            throw new CredenciaisInvalidas("E-mail ou senha inválidos");
        }
        if (usuario.getUsuarioStatus() != UsuarioStatus.Ativo) {
            throw new UsuarioInativo("Usuário inativo");
        }

        limitadorTentativas.limpar(chaveEmail);
        String token = tokenService.gerarToken(usuario);
        return new LoginResponse(token, usuario.getOficina().getOficinaId());
    }

    public UsuarioResponse atualizar(UsuarioUpdateRequest usuarioUpdateRequest, Long id, Long oficinaId){
        Usuario usuario = buscarEntidade(id, oficinaId);
        if (usuarioRepository.existsByEmailAndIdUsuarioNot(usuarioUpdateRequest.email(), id)) {
            throw new RegistroDuplicado("Email ja cadastrado");
        }

        usuario.setEmail(usuarioUpdateRequest.email());
        usuario.setNomeUsuario(usuarioUpdateRequest.nomeUsuario());
        usuario.setSenha(passwordEncoder.encode(usuarioUpdateRequest.senha()));
        usuario.setUsuarioStatus(usuarioUpdateRequest.usuarioStatus());

        return usuarioMapper.paraResposta(usuarioRepository.save(usuario));
    }

    public UsuarioResponse buscar(Long id, Long oficinaId){
        Usuario usuarioEncontrado = buscarEntidade(id, oficinaId);
        return usuarioMapper.paraResposta(usuarioEncontrado);
    }

    public UsuarioResponse criar(UsuarioRequest usuarioRequest, Long oficinaId){
        Usuario usuario = usuarioMapper.paraEntidade(usuarioRequest);
        Oficina oficina = oficinaService.buscarEntidade(oficinaId);
        if (usuarioRepository.existsByEmail(usuario.getEmail())) {
            throw new RegistroDuplicado("Email ja cadastrado");
        }
        usuario.setSenha(passwordEncoder.encode(usuarioRequest.senha()));
        usuario.setUsuarioStatus(UsuarioStatus.Ativo);
        usuario.setOficina(oficina);
        Usuario usuarioSave = usuarioRepository.save(usuario);
        return usuarioMapper.paraResposta(usuarioSave);
    }

    public void excluir(Long id, Long oficinaId){
        Usuario usuario = buscarEntidade(id, oficinaId);
        usuarioRepository.delete(usuario);
    }

    private boolean senhaConfere(String senhaInformada, String hashArmazenado) {
        return hashArmazenado != null && passwordEncoder.matches(senhaInformada, hashArmazenado);
    }
}
