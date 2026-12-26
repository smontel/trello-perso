package com.taskmanager.repository;

import com.taskmanager.entity.Board;
import com.taskmanager.entity.Card;
import com.taskmanager.entity.TaskColumn;
import com.taskmanager.entity.Workspace;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class CardRepositoryTest {

    @Autowired
    private CardRepository cardRepository;

    @Autowired
    private TaskColumnRepository taskColumnRepository;

    @Autowired
    private BoardRepository boardRepository;

    @Autowired
    private WorkspaceRepository workspaceRepository;

    @Test
    void findByTaskColumnIdOrderByPosition_neRenvoieQueLesCartesDeLaColonneDemandeeDansLOrdre() {
        TaskColumn colonne = creerColonne();
        TaskColumn autreColonne = creerColonne();

        cardRepository.save(creerCarte("Carte C", 2, colonne));
        cardRepository.save(creerCarte("Carte A", 0, colonne));
        cardRepository.save(creerCarte("Carte B", 1, colonne));
        cardRepository.save(creerCarte("Carte d'une autre colonne", 0, autreColonne));

        List<Card> cartes = cardRepository.findByTaskColumnIdOrderByPosition(colonne.getId());

        assertThat(cartes).extracting(Card::getName)
                .containsExactly("Carte A", "Carte B", "Carte C");
    }

    private TaskColumn creerColonne() {
        Workspace workspace = new Workspace();
        workspace.setName("Workspace test");
        workspaceRepository.save(workspace);

        Board board = new Board();
        board.setName("Board test");
        board.setWorkspace(workspace);
        boardRepository.save(board);

        TaskColumn colonne = new TaskColumn();
        colonne.setName("Colonne test");
        colonne.setPosition(0);
        colonne.setBoard(board);
        return taskColumnRepository.save(colonne);
    }

    private Card creerCarte(String name, int position, TaskColumn colonne) {
        Card carte = new Card();
        carte.setName(name);
        carte.setPosition(position);
        carte.setTaskColumn(colonne);
        return carte;
    }
}
