# Curious Hat Desktop

Aplicação **desktop** (JavaFX 21) do Curious Hat: uma rede de "hats" (posts curtos que expiram), com modo anônimo.
O app consome uma **API REST** por HTTP: a API local que vem neste projeto, ou o back-end real do Curious Hat no Supabase.

## Como rodar

Pré-requisitos: Java 21+ e Maven.

```powershell
mvn package                 # gera target\curious-hat-desktop.jar (jar executável com tudo dentro)
.\iniciar-api.bat           # 1º terminal: sobe a API REST em http://localhost:8080/api
.\iniciar-app.bat           # abre o app
```

Para gerar o **executável Windows** (com Java embutido, não precisa de Java instalado):

```powershell
.\empacotar.bat             # gera dist\CuriousHat\CuriousHat.exe e dist\CuriousHat\CuriousHatAPI.exe
```

> Dica: deixe o projeto num caminho curto (ex.: `C:\dev\curious-hat`). O jpackage falha em caminhos muito longos.

### Dois back-ends

- **Entrar com um nome** (ex.: `Pessoa Teste`): usa a API REST local. Tem todas as operações (GET, POST, PUT, PATCH, DELETE).
- **Entrar com e-mail e senha**: usa o back-end real do Curious Hat no Supabase (mesma URL e chave pública do `.env.local` do projeto web, já em `SupabaseConfig.java`). Lá o app faz GET (feed), POST (publicar, dar Fogo, queimar via RPC `delete_hat`) e DELETE (tirar o Fogo). **Editar hat não existe no Supabase**: o banco não dá permissão de UPDATE na tabela `hats`, então o botão Editar só aparece no modo API local.

> Se o projeto Supabase estiver pausado (plano gratuito pausa por inatividade), o login por e-mail mostra "Não foi possível conectar ao servidor". Reative o projeto em supabase.com → Dashboard → Restore.

## Arquitetura (separação de responsabilidades)

```
com.curioushat
├── App / Launcher         -> inicialização e navegação entre telas
├── view/*.fxml + css      -> INTERFACE (layout declarativo + estilo padronizado)
├── controller/            -> tratamento de EVENTOS de cada tela (Login, Feed, Form)
├── validator/             -> VALIDAÇÃO (PostValidator), sem nenhuma dependência de tela
├── service/               -> COMUNICAÇÃO com a API
│   ├── IPostService       -> contrato (GET/POST/PUT/PATCH/DELETE)
│   ├── PostServiceApi     -> implementação para a API local
│   ├── PostServiceSupabase-> implementação para o Supabase (back-end real)
│   ├── HttpApiClient      -> HttpClient + timeouts + conversão de erros
│   ├── ApiException       -> erro tipado (CONEXAO, DADOS_INVALIDOS, ...)
│   └── Servicos           -> escolhe qual back-end usar
├── ui/Async, ui/Feedback  -> chamadas fora da thread da tela + mensagens de sucesso/erro
├── model/                 -> Post, Comunidades
└── api/LocalApiServer     -> a API REST simulada (processo separado, dados em memória)
```

## Requisitos atendidos

| Requisito | Onde |
|---|---|
| 3 telas com navegação | Login ↔ Cadastro, Login → Feed → Formulário Novo/Editar Hat (e volta) |
| 3+ interações | busca com debounce, abas (Para você/Identificados/Só anônimos), filtro por comunidade, curtir, **confirmação de exclusão** |
| Formulário com 5+ campos | Novo Hat: Título, Anônimo, Nome, Comunidade, Duração, Tags, Conteúdo (7). Cadastro: Nome completo, E-mail, Nascimento, Nome no site, Vulgo, Senha, Confirmação, Bio (8) |
| Obrigatórios + 2 regras extras | obrigatórios: título, nome, duração, conteúdo. Regras: **tamanho** (título 5-60, nome 3-30, conteúdo 3-280), **intervalo** (duração 1-72 h), **formato** (tags `#tag`, nome só letras/números, duração numérica) |
| Erros indicados ao usuário | mensagem embaixo de cada campo + borda vermelha + aviso geral |
| 3+ operações HTTP | **GET** listar, **POST** criar, **PUT** editar, **PATCH** curtir, **DELETE** queimar |
| Carregamento / sucesso / erro | spinner + botões "Postando..."/"Salvando...", faixa verde de sucesso, faixa vermelha de erro |
| Falha de comunicação | com a API desligada o feed mostra "Sem conexão" + **Tentar novamente**; o formulário mantém o que foi digitado |
| Empacotamento | fat jar (`maven-shade`) + executável Windows (`jpackage`) |

## Roteiro sugerido para a apresentação (≈10 min)

1. **Arquitetura** (2 min): mostrar as pastas acima e explicar por que interface, validação e API estão separadas.
2. **Login/Cadastro**: clicar em Entrar vazio (validação); abrir **Criar conta**, salvar vazio (7 campos com erro), mostrar e-mail inválido e senhas diferentes. Criar a conta (POST /auth/v1/signup) ou entrar com e-mail e senha no Supabase. Para o resto do roteiro, sair e entrar só com um nome (API local).
3. **Feed**: buscar `#provas`, trocar as abas, filtrar por comunidade, curtir (PATCH).
4. **Formulário**: tentar salvar vazio (erros em todos os campos), colocar duração 99 e tag `abc` (regras extras), corrigir e publicar (POST). Mostrar o spinner e a faixa verde.
5. **Editar** o hat (PUT) e **queimar** com confirmação (DELETE).
6. **Falha**: fechar a janela da API, clicar em Atualizar, mostrar "Sem conexão" e que o app continua usável. Subir a API de novo e clicar em **Tentar novamente**.
7. **Empacotamento**: mostrar o `CuriousHat.exe` gerado pelo jpackage.

Obs.: a API guarda os dados em memória, então ao reiniciá-la os hats criados somem e voltam os 4 de exemplo.
