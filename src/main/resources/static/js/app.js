
function searchKnowledge() {
    const input = document.getElementById("searchInput");
    const searchText = input.value.toLowerCase().trim();

    const cards = document.querySelectorAll(".card");

    // Empty search: show all categories
    if (searchText === "") {
        cards.forEach(card => {
            card.style.display = "";
        });
        return;
    }

    let found = 0;

    cards.forEach(card => {
        const content = card.innerText.toLowerCase();

        if (content.includes(searchText)) {
            card.style.display = "";
            found++;
        } else {
            card.style.display = "none";
        }
    });

    if (found > 0) {
        document.querySelector(".explore")
            .scrollIntoView({ behavior: "smooth" });
    } else {
        alert("No knowledge found!");
    }
}

// Automatically restore categories when search is cleared
document.addEventListener("DOMContentLoaded", function() {
    const input = document.getElementById("searchInput");

    input.addEventListener("input", function() {
        if (this.value.trim() === "") {
            document.querySelectorAll(".card").forEach(card => {
                card.style.display = "";
            });
        }
    });
});