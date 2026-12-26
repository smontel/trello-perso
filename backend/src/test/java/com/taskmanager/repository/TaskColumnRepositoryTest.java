package com.taskmanager.repository;

import com.taskmanager.entity.Board;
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
class TaskColumnRepositoryTest {

    @Autowired
    private TaskColumnRepository taskColumnRepository;

    @Autowired
    private BoardRepository boardRepository;

    @Autowired
    private WorkspaceRepository workspaceRepository;

    @Test
    void findByBoardIdOrderByPosition_neRenvoieQueLesColonnesDuBoardDemandeDansLOrdre() {
        Board board = creerBoard();
        Board autreBoard = creerBoard();

        taskColumnRepository.save(creerColonne("Terminé", 2, board));
        taskColumnRepository.save(creerColonne("À faire", 0, board));
        taskColumnRepository.save(creerColonne("En cours", 1, board));
        taskColumnRepository.save(creerColonne("Colonne d'un autre board", 0, autreBoard));

        List<TaskColumn> colonnes = taskColumnRepository.findByBoardIdOrderByPosition(board.getId());

        assertThat(colonnes).extracting(TaskColumn::getName)
                .containsExactly("À faire", "En cours", "Terminé");
    }

    private Board creerBoard() {
        Workspace workspace = new Workspace();
        workspace.setName("Workspace test");
        workspaceRepository.save(workspace);

        Board board = new Board();
        board.setName("Board test");
        board.setWorkspace(workspace);
        return boardRepository.save(board);
    }

    private TaskColumn creerColonne(String name, int position, Board board) {
        TaskColumn colonne = new TaskColumn();
        colonne.setName(name);
        colonne.setPosition(position);
        colonne.setBoard(board);
        return colonne;
    }
}
