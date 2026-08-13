# Merge: artur-consultaDiarios → master

## Estratégia aplicada

- A `master` foi usada como base.
- Todo o diretório `src/` foi atualizado para a versão da branch `artur-consultaDiarios`, pois as alterações de modelo, serviços, CLI e testes formam um refactor coeso e dependente.
- Os demais arquivos da `master` foram preservados.

## Requisitos atendidos pela versão integrada

- RF46: frequência registrada por aula pertencente ao diário.
- RF47: avaliações cadastradas diretamente no diário, com descrição, etapa, peso e nota máxima.
- RF48: notas lançadas por avaliação dentro do diário.
- RF27 revisado: frequência vinculada ao diário do professor.
- RF31 revisado: lançamento de notas nas avaliações do diário.

## Testes antigos removidos

Os testes abaixo usavam contratos anteriores e foram removidos conforme a branch:

- `RF27IntegracaoAvaliacaoTest.java`
- `RF27RegistrarFrequenciaTest.java`
- `RF48LancarNotasDiarioTest.java`

## Validação

Foi confirmada a equivalência integral do diretório `src/` com a branch de origem e a ausência dos três testes incompatíveis.

Não foi possível executar `mvn test` neste ambiente porque o Maven Wrapper precisa baixar o Maven 3.9.9, mas o ambiente está sem acesso externo, e não há Maven instalado localmente. Execute localmente:

```bash
./mvnw test
```

No Windows:

```cmd
mvnw.cmd test
```

## Correção de autorização — RF27/RF31/RF46/RF48

Após revisão, a autorização foi movida também para a camada de serviço:

- `AvaliacaoService.lancarNota` e `alterarNota` agora exigem a matrícula do professor e validam se ele é o responsável pelo diário da avaliação.
- `FrequenciaService.registrarFrequencia`, `registrarPresenca` e `registrarFalta` agora exigem a matrícula do professor e validam a responsabilidade pelo diário.
- A CLI de frequência deixou de aceitar livremente qualquer código de diário e passou a usar a seleção dos diários do professor logado.
- Todos os chamadores e testes existentes foram atualizados para o novo contrato.
- Foram adicionados testes negativos para impedir lançamento/alteração de nota e registro de frequência por professor de outro diário.
- Foi adicionado `RF27RF46FrequenciaDiarioTest.java`, restaurando cobertura específica para frequência por diário.
