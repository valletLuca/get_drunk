package fr.barathon.getdrunk.ui.historique;

import androidx.room.Embedded;
import androidx.room.Relation;

import fr.barathon.getdrunk.model.Bar;
import fr.barathon.getdrunk.model.Historique;

public class HistoriqueWithBar {
    @Embedded
    public Historique historique;
    @Relation(
            parentColumn = "barID",
            entityColumn = "id"
    )
    public Bar bar;

}

