import json
import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

HOOKS_DIR = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(HOOKS_DIR))
import layer_guard  # noqa: E402

MAIN = "app/src/main/kotlin/com/rosenlabs/shelf"


def source(*imports: str) -> str:
    lines = ["package com.rosenlabs.shelf.x", ""] + [f"import {name}" for name in imports] + ["", "class X"]
    return "\n".join(lines)


def write_feature_file(main: Path, feature: str, *imports: str) -> Path:
    """A presentation file of [feature] under the main sources at [main], with [imports]; returns its path."""
    file = main / f"feature/{feature}/presentation/Screen.kt"
    file.parent.mkdir(parents=True, exist_ok=True)
    lines = [f"package com.rosenlabs.shelf.feature.{feature}.presentation", ""] + [f"import {name}" for name in imports]
    file.write_text("\n".join(lines + ["", "class Screen"]), encoding="utf-8")
    return file


class DomainRulesTest(unittest.TestCase):
    path = f"{MAIN}/feature/cart/domain/AddToCartUseCase.kt"

    def test_allows_pure_kotlin_domain_and_javax_inject(self):
        imports = (
            "javax.inject.Inject",
            "kotlinx.coroutines.flow.Flow",
            "com.rosenlabs.shelf.feature.cart.domain.CartRepository",
            "com.rosenlabs.shelf.feature.catalog.domain.Product",
            "com.rosenlabs.shelf.core.domain.Money",
        )
        self.assertEqual([], layer_guard.violations(self.path, source(*imports)))

    def test_rejects_framework_imports(self):
        for imported in ("android.content.Context", "androidx.room.Entity", "retrofit2.http.GET",
                         "kotlinx.serialization.Serializable", "dagger.Module"):
            with self.subTest(imported=imported):
                self.assertIn("pure Kotlin", layer_guard.violations(self.path, source(imported))[0])

    def test_rejects_other_layers_and_framework_core(self):
        self.assertIn("must not import data", layer_guard.violations(
            self.path, source("com.rosenlabs.shelf.feature.cart.data.CartDao"))[0])
        self.assertIn("core.domain", layer_guard.violations(
            self.path, source("com.rosenlabs.shelf.core.database.ShelfDatabase"))[0])


class PresentationRulesTest(unittest.TestCase):
    path = f"{MAIN}/feature/catalog/presentation/CatalogViewModel.kt"

    def test_allows_domain_and_androidx(self):
        imports = ("androidx.lifecycle.ViewModel", "com.rosenlabs.shelf.feature.catalog.domain.GetProductsUseCase")
        self.assertEqual([], layer_guard.violations(self.path, source(*imports)))

    def test_rejects_data_and_di(self):
        for imported in ("com.rosenlabs.shelf.feature.catalog.data.ProductDto",
                         "com.rosenlabs.shelf.feature.catalog.di.CatalogModule"):
            with self.subTest(imported=imported):
                self.assertIn("go through the domain", layer_guard.violations(self.path, source(imported))[0])

    def test_rejects_network_and_database_libraries(self):
        self.assertIn("network or database", layer_guard.violations(self.path, source("androidx.room.Dao"))[0])

    def test_rejects_the_database_and_network_in_core(self):
        for imported in ("com.rosenlabs.shelf.core.database.ShelfDatabase",
                         "com.rosenlabs.shelf.core.network.FakeStoreApi"):
            with self.subTest(imported=imported):
                self.assertIn("network or database", layer_guard.violations(self.path, source(imported))[0])

    def test_allows_the_rest_of_core(self):
        imports = ("com.rosenlabs.shelf.core.designsystem.theme.ShelfTheme", "com.rosenlabs.shelf.core.domain.Money")
        self.assertEqual([], layer_guard.violations(self.path, source(*imports)))


class CrossFeatureAndCoreRulesTest(unittest.TestCase):
    def test_rejects_another_features_internals(self):
        path = f"{MAIN}/feature/cart/data/OfflineFirstCartRepository.kt"
        found = layer_guard.violations(path, source("com.rosenlabs.shelf.feature.catalog.data.ProductDao"))
        self.assertIn("another feature's data", found[0])

    def test_rejects_data_importing_presentation(self):
        path = f"{MAIN}/feature/cart/data/OfflineFirstCartRepository.kt"
        found = layer_guard.violations(path, source("com.rosenlabs.shelf.feature.cart.presentation.CartUiState"))
        self.assertIn("data must not import presentation", found[0])

    def test_rejects_core_importing_a_feature(self):
        path = f"{MAIN}/core/database/ShelfDatabase.kt"
        found = layer_guard.violations(path, source("com.rosenlabs.shelf.feature.cart.data.CartItemEntity"))
        self.assertIn("core must not depend on a feature", found[0])

    def test_ignores_tests_and_files_outside_the_app_package(self):
        imports = source("com.rosenlabs.shelf.feature.cart.data.CartDao", "android.content.Context")
        self.assertEqual([], layer_guard.violations(
            "app/src/test/kotlin/com/rosenlabs/shelf/feature/cart/domain/AddToCartUseCaseTest.kt", imports))
        self.assertEqual([], layer_guard.violations("build.gradle.kts", imports))

    def test_handles_windows_separators(self):
        path = f"{MAIN}/feature/cart/domain/Cart.kt".replace("/", "\\")
        self.assertEqual(1, len(layer_guard.violations(path, source("android.net.Uri"))))


class FeatureCycleTest(unittest.TestCase):

    def test_reports_each_cycle_once(self):
        self.assertEqual(["cart -> catalog -> cart"], layer_guard.feature_cycles(
            {"cart": {"catalog"}, "catalog": {"cart", "exchangerate"}, "exchangerate": set()}))

    def test_allows_one_direction(self):
        self.assertEqual([], layer_guard.feature_cycles(
            {"cart": {"catalog", "exchangerate"}, "catalog": {"exchangerate"}, "exchangerate": set()}))

    def test_flags_an_edit_that_closes_a_cycle(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp) / MAIN
            cart = root / "feature/cart/domain/ObserveCartUseCase.kt"
            catalog = root / "feature/catalog/presentation/CatalogScreen.kt"
            cart.parent.mkdir(parents=True)
            catalog.parent.mkdir(parents=True)
            cart.write_text("package com.rosenlabs.shelf.feature.cart.domain\n"
                            "import com.rosenlabs.shelf.feature.catalog.domain.ProductRepository\n")
            source_text = ("package com.rosenlabs.shelf.feature.catalog.presentation\n"
                           "import com.rosenlabs.shelf.feature.cart.domain.PricedCart\n")
            catalog.write_text(source_text)

            found = layer_guard.cycle_violations(str(catalog), source_text)

            self.assertEqual(["- features import each other: cart -> catalog -> cart"], found)

    def test_ignores_files_outside_the_main_sources(self):
        self.assertEqual([], layer_guard.cycle_violations("app/src/test/kotlin/X.kt", "package x"))

    def test_leaves_out_cycles_the_edited_feature_is_not_part_of(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp) / MAIN
            write_feature_file(root, "cart", "com.rosenlabs.shelf.feature.catalog.domain.Product")
            write_feature_file(root, "catalog", "com.rosenlabs.shelf.feature.cart.domain.CartItem")
            orders = write_feature_file(root, "orders")

            self.assertEqual([], layer_guard.cycle_violations(str(orders), orders.read_text(encoding="utf-8")))


class MainTest(unittest.TestCase):
    def run_hook(self, payload: dict) -> subprocess.CompletedProcess:
        return subprocess.run(
            [sys.executable, str(HOOKS_DIR / "layer_guard.py")],
            input=json.dumps(payload), capture_output=True, text=True,
        )

    def test_flags_an_edited_file_with_exit_code_2(self):
        root = Path(tempfile.mkdtemp(prefix="shelf-layer-test-"))
        self.addCleanup(shutil.rmtree, root, True)
        file = root / MAIN / "feature/cart/domain/Cart.kt"
        file.parent.mkdir(parents=True)
        file.write_text(source("android.net.Uri"), encoding="utf-8")
        result = self.run_hook({"tool_name": "Write", "tool_input": {"file_path": str(file)}})
        self.assertEqual(2, result.returncode)
        self.assertIn("android.net.Uri", result.stderr)

    def test_flags_a_cycle_between_features_with_exit_code_2(self):
        root = Path(tempfile.mkdtemp(prefix="shelf-layer-test-"))
        self.addCleanup(shutil.rmtree, root, True)
        write_feature_file(root / MAIN, "catalog", "com.rosenlabs.shelf.feature.cart.domain.CartItem")
        cart = write_feature_file(root / MAIN, "cart", "com.rosenlabs.shelf.feature.catalog.domain.Product")
        result = self.run_hook({"tool_name": "Edit", "tool_input": {"file_path": str(cart)}})
        self.assertEqual(2, result.returncode)
        self.assertIn("features import each other: cart -> catalog -> cart", result.stderr)

    def test_ignores_other_tools(self):
        result = self.run_hook({"tool_name": "Bash", "tool_input": {"command": "ls"}})
        self.assertEqual(0, result.returncode)


if __name__ == "__main__":
    unittest.main()
