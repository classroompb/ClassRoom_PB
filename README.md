# 🎓 ClassRoomPB

Sistema de gerenciamento acadêmico desenvolvido em **Java 17** para a disciplina de **Engenharia de Software II (2026.1)**.

O projeto funciona por meio de uma interface de linha de comando — **CLI (Command Line Interface)** — e acompanha o ciclo acadêmico de cursos, disciplinas, turmas, matrículas, diários de classe, frequência, avaliações, notas, histórico e relatórios.

---

## 📋 Sumário

- [🎯 Sobre o projeto](#-sobre-o-projeto)
- [👤 Perfis de usuário](#-perfis-de-usuário)
- [✨ Funcionalidades](#-funcionalidades)
- [🏗️ Arquitetura](#️-arquitetura)
- [📁 Estrutura do projeto](#-estrutura-do-projeto)
- [🧰 Tecnologias e ferramentas](#-tecnologias-e-ferramentas)
- [📦 Pré-requisitos](#-pré-requisitos)
- [🛠️ Preparando o ambiente](#️-preparando-o-ambiente)
- [🚀 Executando o sistema](#-executando-o-sistema)
- [💾 Persistência dos dados](#-persistência-dos-dados)
- [🧪 Testes e cobertura](#-testes-e-cobertura)
- [🎨 Padrão de código e estilo](#-padrão-de-código-e-estilo)
- [🌿 Fluxo de contribuição](#-fluxo-de-contribuição)
- [📚 Estrutura de releases](#-estrutura-de-releases)
- [👥 Equipes envolvidas](#-equipes-envolvidas)

---

## 🎯 Sobre o projeto

O **ClassRoomPB** é um sistema acadêmico simplificado que reúne operações administrativas e pedagógicas em uma aplicação de terminal.

A solução foi construída sem frameworks de aplicação, mantendo uma arquitetura em camadas e separando:

- interação com o usuário;
- regras de negócio;
- entidades do domínio;
- acesso e persistência dos dados.

O sistema atende quatro perfis: **Aluno**, **Professor**, **Coordenador** e **Administrador**. Cada perfil possui menus e permissões próprios.

A evolução do projeto introduziu o conceito de **Diário de Classe** como unidade responsável por professor, horário, sala, aulas, frequência, avaliações e notas. Uma turma pode possuir múltiplos diários, como em uma disciplina dividida entre aulas teóricas e práticas.

---

## 👤 Perfis de usuário

### 🎒 Aluno

- Solicitar e cancelar matrícula;
- Consultar turmas e lista de espera;
- Visualizar seus diários;
- Consultar frequência por diário;
- Consultar avaliações, notas e média parcial;
- Consultar situação final e histórico acadêmico.

### 👨‍🏫 Professor

- Visualizar apenas os diários sob sua responsabilidade;
- Registrar presença e falta por aula;
- Cadastrar avaliações no diário;
- Lançar e alterar notas;
- Acompanhar o desempenho dos alunos;
- Fechar o diário após a conclusão das aulas, frequências, avaliações e notas.

### 🧭 Coordenador

- Gerenciar cursos, disciplinas, períodos e ofertas;
- Cadastrar diários vinculados às turmas;
- Consultar todos os diários de uma turma;
- Consultar históricos acadêmicos dos alunos do curso;
- Acompanhar turmas e relatórios acadêmicos.

### ⚙️ Administrador

- Cadastrar e gerenciar usuários;
- Controlar os diferentes perfis de acesso;
- Apoiar a manutenção dos registros básicos do sistema.

---

## ✨ Funcionalidades

- Cadastro e autenticação por matrícula ou e-mail;
- Separação de menus e permissões por perfil;
- Gestão de cursos, disciplinas e pré-requisitos;
- Gestão de períodos letivos;
- Oferta e gerenciamento de turmas;
- Matrícula com validação de:
  - pré-requisitos;
  - disponibilidade de vagas;
  - duplicidade;
  - conflitos de horário;
- Lista de espera com promoção automática;
- Cadastro de múltiplos diários por turma;
- Validação de choque de horário entre diários do professor;
- Registro de frequência por aula pertencente ao diário;
- Cadastro de avaliações com:
  - descrição;
  - etapa;
  - peso;
  - nota máxima;
- Lançamento e alteração de notas por avaliação;
- Cálculo de média parcial e resultado final;
- Fechamento do diário e bloqueio de alterações posteriores;
- Histórico acadêmico consolidado por turma;
- Consultas específicas para aluno, professor e coordenador;
- Relatórios acadêmicos e gerenciais.

---

## 🏗️ Arquitetura

O projeto segue uma arquitetura em camadas:

```text
Usuário
   │
   ▼
CLI
   │
   ▼
Service
   │
   ├── Model
   ├── DTO
   └── Exception
   │
   ▼
Repository
   │
   ▼
Arquivos locais
```

### Responsabilidades

| Camada | Responsabilidade |
|---|---|
| `cli` | Exibir menus, receber entradas e apresentar resultados |
| `service` | Aplicar regras de negócio, validações e permissões |
| `model` | Representar entidades e estados do domínio acadêmico |
| `dto` | Transportar dados específicos entre serviços e consultas |
| `repository` | Abstrair leitura e gravação dos dados |
| `exception` | Representar erros e violações das regras do sistema |

A camada `service` não deve depender da interface de terminal para garantir segurança. Regras como autorização do professor, bloqueio de diário encerrado, matrícula válida e limites de notas são verificadas no próprio serviço.

---

## 📁 Estrutura do projeto

```text
ClassRoomPB/
├── config/
│   └── checkstyle/
│       └── checkstyle.xml
├── dados/
│   └── arquivos de persistência local
├── docs/
│   └── documentação complementar
├── src/
│   ├── main/
│   │   └── java/
│   │       └── org/example/classroompb/
│   │           ├── cli/
│   │           ├── dto/
│   │           ├── exception/
│   │           ├── model/
│   │           ├── repository/
│   │           └── service/
│   └── test/
│       └── java/
│           └── classroompb/
│               └── service/
├── CONTRIBUTING.md
├── STYLE_GUIDE.md
├── pom.xml
├── mvnw
├── mvnw.cmd
└── README.md
```

### Organização das classes

- Classes de domínio devem permanecer em `model`;
- Regras e operações do sistema devem permanecer em `service`;
- Persistência deve ser implementada em `repository`;
- A CLI deve apenas coletar dados e chamar os serviços;
- Objetos usados somente para retorno de consultas devem ficar em `dto`;
- Exceções específicas devem ficar em `exception`;
- Testes JUnit devem seguir o pacote e a organização esperados pelo projeto.

---

## 🧰 Tecnologias e ferramentas

- ☕ **Java 17**
- 📦 **Apache Maven**
- 🧪 **JUnit 5**
- 📊 **JaCoCo** para análise de cobertura
- 🎨 **Spotless**
- 🧹 **google-java-format**, estilo AOSP
- 🔎 **Checkstyle**
- 🗃️ **Gson**
- 💾 Persistência em arquivos locais
- 🌿 Git e GitHub para versionamento

O projeto não utiliza Spring Boot, Hibernate, JPA ou banco de dados SQL.

---

## 📦 Pré-requisitos

- **JDK 17** ou superior;
- Git, caso o projeto seja obtido por clonagem;
- Terminal, PowerShell, Prompt de Comando ou IDE Java;
- Maven instalado globalmente é opcional, pois o projeto inclui o **Maven Wrapper**.

Confira a instalação do Java:

```bash
java -version
```

O resultado deve indicar a versão 17 ou superior.

---

## 🛠️ Preparando o ambiente

### 💻 Windows

1. Instale o JDK 17 ou superior;
2. Clone ou baixe o repositório;
3. Abra a pasta raiz no terminal;
4. Utilize `mvnw.cmd` nos comandos Maven.

```cmd
git clone <URL_DO_REPOSITORIO>
cd ClassRoomPB
mvnw.cmd clean test
```

No PowerShell também é possível usar:

```powershell
.\mvnw.cmd clean test
```

### 🐧 Linux

```bash
git clone <URL_DO_REPOSITORIO>
cd ClassRoomPB
chmod +x mvnw
./mvnw clean test
```

### 🍎 macOS

```bash
git clone <URL_DO_REPOSITORIO>
cd ClassRoomPB
chmod +x mvnw
./mvnw clean test
```

### IDE recomendada

O projeto pode ser aberto no VS Code, IntelliJ IDEA ou Eclipse.

Para o VS Code, recomenda-se instalar:

- Extension Pack for Java;
- Test Runner for Java;
- Maven for Java;
- SonarLint, opcionalmente.

---

## 🚀 Executando o sistema

A aplicação é iniciada pela classe principal da CLI:

```text
src/main/java/org/example/classroompb/cli/CLI.java
```

### Pela IDE

1. Abra o projeto como projeto Maven;
2. Aguarde o carregamento das dependências;
3. Abra `CLI.java`;
4. Execute o método `main`;
5. Interaja com os menus pelo terminal da IDE.

### Pelo terminal

Primeiro, compile e valide o projeto:

**Windows**

```cmd
mvnw.cmd clean test
```

**Linux/macOS**

```bash
./mvnw clean test
```

A forma mais segura de iniciar a aplicação é executar `CLI.java` pela IDE, pois o `pom.xml` atual não configura um empacotamento executável nem um plugin específico para iniciar a classe principal.

---

## 💾 Persistência dos dados

Os dados são armazenados localmente em arquivos, abstraídos pelas classes da camada `repository`.

Exemplos de informações persistidas:

- usuários;
- cursos;
- disciplinas;
- períodos letivos;
- turmas;
- diários;
- avaliações;
- notas;
- registros de frequência.

Os arquivos gerados durante a execução não devem ser alterados manualmente. Mudanças diretas podem provocar inconsistência ou incompatibilidade na desserialização.

Para iniciar um ambiente de testes limpo, utilize apenas os procedimentos previstos nos testes ou faça backup dos arquivos antes de removê-los.

---

## 🧪 Testes e cobertura

A suíte automatizada utiliza **JUnit 5** e é executada pelo Maven.

### Executar os testes

**Windows**

```cmd
mvnw.cmd clean test
```

**Linux/macOS**

```bash
./mvnw clean test
```

### Gerar a cobertura

Com o JaCoCo configurado no `pom.xml`:

**Windows**

```cmd
mvnw.cmd clean verify
```

**Linux/macOS**

```bash
./mvnw clean verify
```

O relatório HTML pode ser consultado em:

```text
target/site/jacoco/index.html
```

### Escopo prioritário de cobertura

Os testes dão atenção especial aos pacotes:

- `model`: entidades, estados, validações e transições do domínio;
- `service`: regras de negócio, permissões, cálculos e coordenação dos fluxos.

Esses pacotes concentram o maior risco funcional do sistema. A CLI é validada também por execução manual, enquanto os repositórios concentram a infraestrutura de persistência.

Resultados obtidos no relatório de cobertura:

| Pacote | Instruções | Linhas | Branches |
|---|---:|---:|---:|
| `model` | 100% | 100% | 100% |
| `service` | 88% | aproximadamente 90% | 73% |
| `model + service` | aproximadamente 91,3% | aproximadamente 92,2% | aproximadamente 76,3% |

A cobertura não substitui os testes manuais dos menus e dos fluxos integrados.

---

## 🎨 Padrão de código e estilo

O padrão do projeto está detalhado em:

- [`STYLE_GUIDE.md`](STYLE_GUIDE.md);
- [`CONTRIBUTING.md`](CONTRIBUTING.md).

A diretriz principal é:

> O código deve parecer escrito por uma única voz. Consistência é mais importante que preferência individual.

### Formatação

O projeto utiliza:

- **Spotless**;
- **google-java-format**;
- estilo **AOSP**, com indentação de 4 espaços;
- remoção automática de imports não utilizados.

Formatar o código:

```bash
./mvnw spotless:apply
```

Verificar a formatação sem alterar arquivos:

```bash
./mvnw spotless:check
```

No Windows:

```cmd
mvnw.cmd spotless:apply
mvnw.cmd spotless:check
```

### Análise estática

O Checkstyle verifica, entre outras regras:

- nomes de classes, métodos, membros e constantes;
- ausência de imports com `*`;
- imports redundantes ou não utilizados;
- uso obrigatório de chaves em estruturas condicionais;
- blocos vazios;
- queda não intencional entre casos de `switch`;
- comparação correta de `String` com `.equals()`;
- uma instrução por linha.

Executar:

```bash
./mvnw checkstyle:check
```

### Regras essenciais

- Classes: `PascalCase`;
- Métodos e variáveis: `camelCase`;
- Constantes: `UPPER_SNAKE_CASE`;
- Sempre usar `{ }` em `if`, `else`, `for`, `while` e estruturas semelhantes;
- Não usar imports estrela;
- Não comparar `String` com `==`;
- Evitar métodos que misturem interface, regra de negócio e persistência;
- Manter validações de negócio na camada `service`;
- Adicionar ou atualizar testes sempre que uma regra for modificada;
- Não commitar arquivos gerados em `target/`.

### Níveis das regras

- **must**: obrigatório;
- **should**: orientação forte, com desvio justificado;
- **may**: recomendação opcional.

---

## 🌿 Fluxo de contribuição

### Antes de iniciar

1. Atualize a branch base;
2. Crie uma branch específica para a alteração;
3. Evite misturar funcionalidades diferentes no mesmo conjunto de commits.

Exemplo:

```bash
git checkout master
git pull origin master
git checkout -b dev/rfXX-descricao
```

### Antes de cada commit

```bash
./mvnw spotless:apply
./mvnw test
```

### Antes de abrir um Pull Request

```bash
./mvnw spotless:check
./mvnw checkstyle:check
./mvnw clean verify
```

Checklist recomendado:

- [ ] O código compila;
- [ ] A suíte JUnit passa sem erros;
- [ ] Os testes da regra alterada foram criados ou atualizados;
- [ ] O Spotless foi executado;
- [ ] O Checkstyle foi verificado;
- [ ] Não há arquivos de `target/` no commit;
- [ ] A documentação foi atualizada quando necessário;
- [ ] O PR descreve o requisito funcional ou correção realizada.

---

## 📚 Estrutura de releases

| Release | Foco | Requisitos |
|---|---|---|
| Release 1 | Núcleo acadêmico | RF01 – RF14 |
| Release 2 | Matrícula e acompanhamento | RF15 – RF30 |
| Release 3 | Avaliações, histórico e relatórios | RF31 – RF43 |
| Release 4 | Diário de Classe e refatoração de requisitos | RF44 – RF51, com revisão de RF11, RF12, RF27, RF31, RF35 e RF37 |

### Release 4 — Diário de Classe

A release introduziu:

- cadastro de diários;
- múltiplos diários por turma;
- frequência por aula do diário;
- avaliações vinculadas ao diário;
- notas por avaliação;
- fechamento e bloqueio do diário;
- histórico consolidado por turma;
- consultas por perfil.

---

## 👥 Equipes envolvidas

O projeto passou por uma troca de grupos durante seu desenvolvimento. O registro das duas equipes é mantido para preservar o histórico de autoria e evolução do sistema.

### Equipe atual — continuidade e módulo de Diário de Classe

- **Artur Oliveira Praxedes**
- **Danilo Nascimento de Freitas**
- **Luiz Manoel Magalhães da Silveira**

### Equipe anterior — desenvolvimento das releases iniciais

- **Danilo**
- **Henzo**
- **Maria Clara**

---

## 📄 Documentação complementar

- [`STYLE_GUIDE.md`](STYLE_GUIDE.md): justificativas e regras completas de estilo;
- [`CONTRIBUTING.md`](CONTRIBUTING.md): fluxo prático para commits e Pull Requests;
- `docs/`: diagramas e documentação técnica;
- `Releases/`: materiais relacionados às entregas;
- relatórios de testes e cobertura gerados em `target/`.

---

## ✅ Estado do projeto

O ClassRoomPB possui as funcionalidades acadêmicas centrais implementadas, testes automatizados com JUnit e padronização de código com Spotless e Checkstyle.

Antes de utilizar ou contribuir, execute:

```bash
./mvnw spotless:check
./mvnw checkstyle:check
./mvnw clean test
```
