import { useCallback, useEffect, useState } from "react";
import {
  Alert,
  ActivityIndicator,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  TouchableOpacity,
  Platform,
  View,
} from "react-native";
import {
  ApiError,
  clearActiveShoppingChecklists,
  createShoppingChecklist,
  deleteShoppingChecklistItem,
  fetchShoppingChecklists,
  getErrorMessage,
  registerPurchasedItems,
  setChecklistItemPurchased,
  ShoppingChecklist,
} from "../services/api";
import { IngredientUnit } from "../types";

interface Props {
  onBack: () => void;
  onRefreshIngredients: () => Promise<void>;
}

type DraftItem = {
  ingredientName: string;
  quantity: number;
  unit: IngredientUnit;
};

const UNIT_OPTIONS: { value: IngredientUnit; label: string }[] = [
  { value: "PIECE", label: "개" },
  { value: "GRAM", label: "g" },
  { value: "MILLILITER", label: "ml" },
];

export default function ShoppingChecklistScreen({ onBack, onRefreshIngredients }: Props) {
  const [checklists, setChecklists] = useState<ShoppingChecklist[]>([]);
  const [ingredientName, setIngredientName] = useState("");
  const [quantity, setQuantity] = useState("1");
  const [unit, setUnit] = useState<IngredientUnit>("PIECE");
  const [draftItems, setDraftItems] = useState<DraftItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState<string | null>(null);

  const loadChecklists = useCallback(async () => {
    try {
      setChecklists(await fetchShoppingChecklists());
      setNotice(null);
    } catch (error) {
      setNotice(getErrorMessage(error));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void Promise.resolve().then(loadChecklists);
  }, [loadChecklists]);

  const addDraftItem = () => {
    const parsedQuantity = Number(quantity);
    if (!ingredientName.trim()) {
      setNotice("장볼 재료 이름을 입력해 주세요.");
      return;
    }
    if (!Number.isFinite(parsedQuantity) || parsedQuantity <= 0) {
      setNotice("수량은 0보다 큰 숫자로 입력해 주세요.");
      return;
    }
    setDraftItems((items) => [...items, {
      ingredientName: ingredientName.trim(),
      quantity: parsedQuantity,
      unit,
    }]);
    setIngredientName("");
    setQuantity("1");
    setNotice(null);
  };

  const createChecklist = async () => {
    const items = [...draftItems];
    const parsedQuantity = Number(quantity);
    if (ingredientName.trim()) {
      if (!Number.isFinite(parsedQuantity) || parsedQuantity <= 0) {
        setNotice("수량은 0보다 큰 숫자로 입력해 주세요.");
        return;
      }
      items.push({ ingredientName: ingredientName.trim(), quantity: parsedQuantity, unit });
    }
    if (items.length === 0) {
      setNotice("체크리스트에 재료를 하나 이상 추가해 주세요.");
      return;
    }

    setBusy(true);
    try {
      const created = await createShoppingChecklist(items);
      setChecklists((current) => [created, ...current]);
      setDraftItems([]);
      setIngredientName("");
      setQuantity("1");
      setNotice("장보기 체크리스트를 만들었어요.");
    } catch (error) {
      setNotice(getErrorMessage(error));
    } finally {
      setBusy(false);
    }
  };

  const removeItem = async (checklistId: number, itemId: number) => {
    setBusy(true);
    try {
      await deleteShoppingChecklistItem(checklistId, itemId);
      await loadChecklists();
      setNotice("체크리스트에서 재료를 삭제했어요.");
    } catch (error) {
      setNotice(getErrorMessage(error));
    } finally {
      setBusy(false);
    }
  };

  const clearActiveChecklists = () => {
    if (checklists.length === 0 || busy) return;
    const clear = () => {
      setBusy(true);
      void clearActiveShoppingChecklists()
        .then(() => {
          setChecklists([]);
          setNotice("진행 중인 장보기 목록을 초기화했어요.");
        })
        .catch((error: unknown) => setNotice(getErrorMessage(error)))
        .finally(() => setBusy(false));
    };
    const message = "진행 중인 장보기 목록을 모두 삭제할까요? 냉장고에 등록된 재료는 삭제되지 않습니다.";
    if (Platform.OS === "web") {
      if (typeof window !== "undefined" && window.confirm(message)) clear();
      return;
    }
    Alert.alert("진행 중인 목록 초기화", message, [
      { text: "취소", style: "cancel" },
      { text: "초기화", style: "destructive", onPress: clear },
    ]);
  };

  const togglePurchased = async (checklistId: number, itemId: number, purchased: boolean) => {
    setBusy(true);
    try {
      const updated = await setChecklistItemPurchased(checklistId, itemId, purchased);
      setChecklists((current) => current.map((checklist) =>
        checklist.id === updated.id ? updated : checklist
      ));
      setNotice(null);
    } catch (error) {
      setNotice(getErrorMessage(error));
    } finally {
      setBusy(false);
    }
  };

  const registerPurchased = async (checklist: ShoppingChecklist) => {
    const unregisteredPurchased = checklist.items.filter((item) => item.purchased && !item.registered);
    if (unregisteredPurchased.length === 0) {
      setNotice("먼저 구매한 재료를 체크해 주세요.");
      return;
    }

    setBusy(true);
    try {
      const result = await registerPurchasedItems(checklist.id);
      await loadChecklists();
      if (result.registeredCount > 0) await onRefreshIngredients();
      const skippedMessage = result.skippedCount > 0
        ? ` 재료 목록에 없는 ${result.skippedCount}개 항목은 냉장고 등록을 건너뛰었어요.`
        : "";
      setNotice(`구매한 재료 ${result.registeredCount}개를 냉장고에 등록했어요.${skippedMessage}`);
    } catch (error) {
      const message = error instanceof ApiError && error.status === 404
        ? "재료 목록을 확인할 수 없어요. 새로고침 후 다시 시도해 주세요."
        : getErrorMessage(error);
      setNotice(message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <View style={styles.container}>
      <View style={styles.header}>
        <TouchableOpacity onPress={onBack} style={styles.backButton} accessibilityLabel="뒤로 가기">
          <Text style={styles.backButtonText}>‹</Text>
        </TouchableOpacity>
        <View>
          <Text style={styles.eyebrow}>SMART SHOPPING</Text>
          <Text style={styles.title}>장보기 체크리스트</Text>
        </View>
        <View style={styles.headerSpacer} />
      </View>

      <ScrollView contentContainerStyle={styles.content} showsVerticalScrollIndicator={false}>
        <View style={styles.createCard}>
          <Text style={styles.sectionTitle}>새 목록 만들기</Text>
          <Text style={styles.helper}>장볼 재료를 입력하고 목록에 추가하세요.</Text>
          <View style={styles.inputRow}>
            <TextInput
              style={[styles.input, styles.nameInput]}
              placeholder="재료 이름"
              placeholderTextColor="#9aa6a1"
              value={ingredientName}
              onChangeText={setIngredientName}
              maxLength={100}
            />
            <TextInput
              style={[styles.input, styles.quantityInput]}
              placeholder="수량"
              placeholderTextColor="#9aa6a1"
              value={quantity}
              onChangeText={setQuantity}
              keyboardType="decimal-pad"
            />
          </View>
          <View style={styles.formActions}>
            <View style={styles.unitOptions}>
              {UNIT_OPTIONS.map((option) => (
                <TouchableOpacity
                  key={option.value}
                  style={[styles.unitButton, unit === option.value && styles.unitButtonActive]}
                  onPress={() => setUnit(option.value)}
                >
                  <Text style={[styles.unitText, unit === option.value && styles.unitTextActive]}>
                    {option.label}
                  </Text>
                </TouchableOpacity>
              ))}
            </View>
            <TouchableOpacity style={styles.addButton} onPress={addDraftItem}>
              <Text style={styles.addButtonText}>항목 추가</Text>
            </TouchableOpacity>
          </View>
          {draftItems.length > 0 && (
            <View style={styles.draftList}>
              {draftItems.map((item, index) => (
                <View key={`${item.ingredientName}-${index}`} style={styles.draftRow}>
                  <Text style={styles.draftText}>
                    {item.ingredientName} · {item.quantity}{UNIT_OPTIONS.find((option) => option.value === item.unit)?.label}
                  </Text>
                  <TouchableOpacity onPress={() => setDraftItems((items) => items.filter((_, i) => i !== index))}>
                    <Text style={styles.removeText}>삭제</Text>
                  </TouchableOpacity>
                </View>
              ))}
            </View>
          )}
          <TouchableOpacity style={[styles.createButton, busy && styles.disabledButton]} onPress={createChecklist} disabled={busy}>
            <Text style={styles.createButtonText}>체크리스트 저장</Text>
          </TouchableOpacity>
        </View>

        <View style={styles.listHeading}>
          <Text style={styles.sectionTitle}>진행 중인 목록</Text>
          <Text style={styles.countText}>{checklists.length}개</Text>
        </View>

        {loading ? (
          <ActivityIndicator color="#3a846b" style={styles.loader} />
        ) : checklists.length === 0 ? (
          <View style={styles.emptyCard}>
            <Text style={styles.emptyTitle}>아직 장보기 목록이 없어요</Text>
            <Text style={styles.helper}>위에서 재료를 추가해 첫 목록을 만들어 보세요.</Text>
          </View>
        ) : checklists.map((checklist) => (
          <View key={checklist.id} style={styles.checklistCard}>
            <View style={styles.checklistHeading}>
              <Text style={styles.checklistTitle}>장보기 목록</Text>
              <Text style={styles.dateText}>{String(checklist.createdAt).slice(0, 10)}</Text>
            </View>
            {checklist.items.map((item) => (
              <View key={item.id} style={styles.checklistItem}>
                <TouchableOpacity
                  style={styles.checkItemToggle}
                  onPress={() => void togglePurchased(checklist.id, item.id, !item.purchased)}
                  disabled={busy || item.registered}
                >
                  <View style={[styles.checkbox, item.purchased && styles.checkboxChecked]}>
                    {item.purchased && <Text style={styles.checkmark}>✓</Text>}
                  </View>
                  <View style={styles.itemDetails}>
                    <Text style={[styles.itemName, item.purchased && styles.itemPurchased]}>
                      {item.ingredientName}
                    </Text>
                    <Text style={styles.itemQuantity}>
                      {item.quantity}{UNIT_OPTIONS.find((option) => option.value === item.unit)?.label}
                    </Text>
                  </View>
                </TouchableOpacity>
                {item.registered
                  ? <Text style={styles.registeredBadge}>냉장고 등록됨</Text>
                  : (
                    <TouchableOpacity
                      onPress={() => void removeItem(checklist.id, item.id)}
                      disabled={busy}
                      accessibilityLabel={`${item.ingredientName} 삭제`}
                      style={styles.savedRemoveButton}
                    >
                      <Text style={styles.removeText}>삭제</Text>
                    </TouchableOpacity>
                  )}
              </View>
            ))}
            <TouchableOpacity
              style={[styles.registerButton, busy && styles.disabledButton]}
              onPress={() => void registerPurchased(checklist)}
              disabled={busy}
            >
              <Text style={styles.registerButtonText}>구매한 재료를 냉장고에 등록</Text>
            </TouchableOpacity>
          </View>
        ))}
        {!loading && (
          <TouchableOpacity
            style={[styles.clearButton, (checklists.length === 0 || busy) && styles.disabledButton]}
            onPress={clearActiveChecklists}
            disabled={checklists.length === 0 || busy}
          >
            <Text style={styles.clearButtonText}>진행 중인 목록 초기화</Text>
          </TouchableOpacity>
        )}
        {notice && <Text style={styles.notice}>{notice}</Text>}
      </ScrollView>
    </View>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: "#f7f9f7" },
  header: { minHeight: 76, paddingHorizontal: 18, paddingTop: 16, paddingBottom: 12, flexDirection: "row", alignItems: "center", justifyContent: "space-between", backgroundColor: "#fff", borderBottomWidth: 1, borderBottomColor: "#e8eeea" },
  backButton: { width: 34, height: 34, borderRadius: 11, backgroundColor: "#edf3ef", alignItems: "center", justifyContent: "center" },
  backButtonText: { fontSize: 26, color: "#476159", lineHeight: 28 },
  eyebrow: { fontSize: 9, fontWeight: "800", color: "#55a384", letterSpacing: 1.4 },
  title: { fontSize: 18, fontWeight: "bold", color: "#233b35" },
  headerSpacer: { width: 34 },
  content: { padding: 18, paddingBottom: 32 },
  createCard: { padding: 16, backgroundColor: "#fff", borderRadius: 16, borderWidth: 1, borderColor: "#e0e8e4", marginBottom: 22 },
  sectionTitle: { fontSize: 16, fontWeight: "bold", color: "#233b35" },
  helper: { fontSize: 11, color: "#788983", marginTop: 5, marginBottom: 12 },
  inputRow: { flexDirection: "row", gap: 8 },
  input: { height: 42, borderRadius: 10, borderWidth: 1, borderColor: "#d8e3de", backgroundColor: "#f8faf8", paddingHorizontal: 11, color: "#233b35", fontSize: 12 },
  nameInput: { flex: 1 },
  quantityInput: { width: 78, textAlign: "center" },
  formActions: { flexDirection: "row", alignItems: "center", justifyContent: "space-between", marginTop: 9 },
  unitOptions: { flexDirection: "row", gap: 5 },
  unitButton: { minWidth: 36, paddingHorizontal: 9, paddingVertical: 7, borderRadius: 8, backgroundColor: "#f0f4f1" },
  unitButtonActive: { backgroundColor: "#e2f1e9" },
  unitText: { color: "#788983", textAlign: "center", fontSize: 10 },
  unitTextActive: { color: "#2f745b", fontWeight: "bold" },
  addButton: { paddingHorizontal: 12, paddingVertical: 8, backgroundColor: "#e8f4ef", borderRadius: 8 },
  addButtonText: { color: "#2f745b", fontSize: 10, fontWeight: "bold" },
  draftList: { marginTop: 10, padding: 10, borderRadius: 10, backgroundColor: "#f8faf8" },
  draftRow: { flexDirection: "row", justifyContent: "space-between", alignItems: "center", paddingVertical: 5 },
  draftText: { color: "#3a564d", fontSize: 11 },
  removeText: { color: "#b84747", fontSize: 10 },
  createButton: { height: 42, justifyContent: "center", alignItems: "center", backgroundColor: "#3a846b", borderRadius: 10, marginTop: 14 },
  createButtonText: { color: "#fff", fontSize: 12, fontWeight: "bold" },
  disabledButton: { opacity: 0.6 },
  listHeading: { flexDirection: "row", alignItems: "center", justifyContent: "space-between", marginBottom: 10 },
  countText: { color: "#648078", fontSize: 11, fontWeight: "700" },
  loader: { marginVertical: 26 },
  emptyCard: { padding: 20, alignItems: "center", backgroundColor: "#fff", borderRadius: 14 },
  emptyTitle: { color: "#3a564d", fontSize: 13, fontWeight: "bold" },
  checklistCard: { padding: 14, marginBottom: 12, backgroundColor: "#fff", borderRadius: 14, borderWidth: 1, borderColor: "#e0e8e4" },
  checklistHeading: { flexDirection: "row", justifyContent: "space-between", alignItems: "center", marginBottom: 6 },
  checklistTitle: { fontSize: 13, color: "#233b35", fontWeight: "bold" },
  dateText: { color: "#9aa6a1", fontSize: 9 },
  checklistItem: { flexDirection: "row", alignItems: "center", paddingVertical: 8, borderBottomWidth: 1, borderBottomColor: "#f0f3f1" },
  checkItemToggle: { flex: 1, flexDirection: "row", alignItems: "center", paddingVertical: 2 },
  checkbox: { width: 19, height: 19, borderWidth: 1, borderColor: "#c5d3cb", borderRadius: 6, marginRight: 10, alignItems: "center", justifyContent: "center" },
  checkboxChecked: { borderColor: "#3a846b", backgroundColor: "#3a846b" },
  checkmark: { color: "#fff", fontSize: 12, fontWeight: "bold" },
  itemDetails: { flex: 1 },
  itemName: { color: "#3a564d", fontSize: 12 },
  itemPurchased: { color: "#9aa6a1", textDecorationLine: "line-through" },
  itemQuantity: { color: "#788983", fontSize: 10, marginRight: 7 },
  registeredBadge: { color: "#3a846b", fontSize: 8, fontWeight: "bold" },
  savedRemoveButton: { paddingHorizontal: 8, paddingVertical: 6 },
  registerButton: { marginTop: 12, paddingVertical: 11, backgroundColor: "#edf5f0", borderRadius: 9, alignItems: "center" },
  registerButtonText: { color: "#2f745b", fontSize: 10, fontWeight: "bold" },
  clearButton: { marginTop: 4, paddingVertical: 12, alignItems: "center", borderWidth: 1, borderColor: "#f0caca", borderRadius: 10, backgroundColor: "#fff7f7" },
  clearButtonText: { color: "#b84747", fontSize: 11, fontWeight: "bold" },
  notice: { marginTop: 14, padding: 11, borderRadius: 10, backgroundColor: "#fff6e8", color: "#8b6500", fontSize: 11, lineHeight: 16 },
});
