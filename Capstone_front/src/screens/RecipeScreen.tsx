import { useCallback, useEffect, useMemo, useState } from "react";
import * as ImagePicker from "expo-image-picker";
import {
  ActivityIndicator,
  Image,
  Modal,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  TouchableOpacity,
  View,
} from "react-native";
import {
  createRecipe,
  createRecipeComment,
  deleteRecipe,
  fetchRecipeComments,
  fetchRecipes,
  getErrorMessage,
  RecipeComment,
  RecipeInput,
  RecipeResponse,
  updateRecipe,
  uploadRecipeImage,
} from "../services/api";
import { Ingredient } from "../types";

interface Props {
  ingredients: Ingredient[];
  memberId: number;
  onBack: () => void;
}

type LocalRecipe = RecipeResponse & {
  comments: RecipeComment[];
  source: "curated" | "user";
};

type SortMode = "recent" | "comments";

function toLocalRecipe(recipe: RecipeResponse, memberId: number): LocalRecipe {
  return {
    ...recipe,
    image: recipe.image || null,
    tags: recipe.tags ?? [],
    steps: recipe.steps ?? [],
    comments: [],
    source: recipe.authorId === memberId ? "user" : "curated",
  };
}

export default function RecipeScreen({ ingredients, memberId, onBack }: Props) {
  const [recipes, setRecipes] = useState<LocalRecipe[]>([]);
  const [selectedRecipe, setSelectedRecipe] = useState<LocalRecipe | null>(null);
  const [editingRecipe, setEditingRecipe] = useState<LocalRecipe | null>(null);
  const [isEditorOpen, setIsEditorOpen] = useState(false);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [sortMode, setSortMode] = useState<SortMode>("recent");
  const [notice, setNotice] = useState<string | null>(null);
  const [newTitle, setNewTitle] = useState("");
  const [newDescription, setNewDescription] = useState("");
  const [newTime, setNewTime] = useState("");
  const [newCalories, setNewCalories] = useState("");
  const [newTags, setNewTags] = useState("");
  const [newSteps, setNewSteps] = useState("");
  const [imageAsset, setImageAsset] = useState<ImagePicker.ImagePickerAsset | null>(null);
  const [imageUri, setImageUri] = useState<string | null>(null);
  const [imageRemoved, setImageRemoved] = useState(false);
  const [newCommentText, setNewCommentText] = useState("");
  const [loadingComments, setLoadingComments] = useState(false);

  const loadRecipes = useCallback(async () => {
    try {
      const loaded = await fetchRecipes();
      setRecipes(loaded.map((recipe) => toLocalRecipe(recipe, memberId)));
      setNotice(null);
    } catch (error) {
      setNotice(getErrorMessage(error));
    } finally {
      setLoading(false);
    }
  }, [memberId]);

  useEffect(() => {
    void Promise.resolve().then(loadRecipes);
  }, [loadRecipes]);

  const sortedRecipes = useMemo(() => [...recipes].sort((a, b) => {
    if (sortMode === "comments") return b.commentCount - a.commentCount;
    return Date.parse(b.createdAt) - Date.parse(a.createdAt);
  }), [recipes, sortMode]);

  const resetEditor = () => {
    setEditingRecipe(null);
    setNewTitle("");
    setNewDescription("");
    setNewTime("");
    setNewCalories("");
    setNewTags("");
    setNewSteps("");
    setImageAsset(null);
    setImageUri(null);
    setImageRemoved(false);
  };

  const openCreate = () => {
    resetEditor();
    setNotice(null);
    setIsEditorOpen(true);
  };

  const openEdit = (recipe: LocalRecipe) => {
    setEditingRecipe(recipe);
    setNewTitle(recipe.title);
    setNewDescription(recipe.description);
    setNewTime(recipe.time);
    setNewCalories(recipe.calories);
    setNewTags(recipe.tags.join(", "));
    setNewSteps(recipe.steps.join("\n"));
    setImageAsset(null);
    setImageUri(recipe.image);
    setImageRemoved(false);
    setSelectedRecipe(null);
    setNotice(null);
    setIsEditorOpen(true);
  };

  const openDetails = async (recipe: LocalRecipe) => {
    setSelectedRecipe(recipe);
    setNewCommentText("");
    setLoadingComments(true);
    try {
      const comments = await fetchRecipeComments(recipe.id);
      setSelectedRecipe((current) => current?.id === recipe.id ? { ...current, comments } : current);
      setRecipes((current) => current.map((item) =>
        item.id === recipe.id ? { ...item, comments, commentCount: comments.length } : item
      ));
    } catch (error) {
      setNotice(getErrorMessage(error));
    } finally {
      setLoadingComments(false);
    }
  };

  const chooseImage = async () => {
    try {
      const result = await ImagePicker.launchImageLibraryAsync({
        mediaTypes: ["images"],
        allowsEditing: true,
        aspect: [4, 3],
        quality: 0.8,
      });
      if (result.canceled) return;
      const asset = result.assets[0];
      if (asset.fileSize != null && asset.fileSize > 10 * 1024 * 1024) {
        setNotice("이미지는 10MB 이하로 선택해 주세요.");
        return;
      }
      if (asset.mimeType && !["image/jpeg", "image/png", "image/webp"].includes(asset.mimeType)) {
        setNotice("JPEG, PNG 또는 WebP 이미지만 등록할 수 있어요.");
        return;
      }
      setImageAsset(asset);
      setImageUri(asset.uri);
      setImageRemoved(false);
      setNotice(null);
    } catch (error) {
      setNotice(`사진을 선택하지 못했어요. ${getErrorMessage(error)}`);
    }
  };

  const saveRecipe = async () => {
    const title = newTitle.trim();
    const description = newDescription.trim();
    const time = newTime.trim();
    const calories = newCalories.trim();
    const steps = newSteps.split(/\r?\n/).map((step) => step.trim()).filter(Boolean);
    const tags = newTags.split(",").map((tag) => tag.trim()).filter(Boolean);

    if (!title || title.length > 100) {
      setNotice("레시피 이름은 1자 이상 100자 이하로 입력해 주세요.");
      return;
    }
    if (description.length > 500 || time.length > 30 || calories.length > 30 || steps.some((step) => step.length > 500)) {
      setNotice("설명, 조리 시간, 칼로리 또는 조리 순서의 글자 수를 확인해 주세요.");
      return;
    }

    setSaving(true);
    setNotice(null);
    try {
      let image = imageRemoved ? null : editingRecipe?.image ?? null;
      if (imageAsset) image = await uploadRecipeImage(imageAsset);

      const input: RecipeInput = { title, description, image, time, calories, tags, steps };
      const saved = editingRecipe
        ? await updateRecipe(editingRecipe.id, input)
        : await createRecipe(input);
      setRecipes((current) => editingRecipe
        ? current.map((item) => item.id === saved.id ? toLocalRecipe(saved, memberId) : item)
        : [toLocalRecipe(saved, memberId), ...current]);
      setIsEditorOpen(false);
      resetEditor();
      setNotice(editingRecipe ? "레시피를 수정했어요." : "레시피를 등록했어요.");
    } catch (error) {
      setNotice(getErrorMessage(error));
    } finally {
      setSaving(false);
    }
  };

  const removeRecipe = async (recipe: LocalRecipe) => {
    setSaving(true);
    try {
      await deleteRecipe(recipe.id);
      setRecipes((current) => current.filter((item) => item.id !== recipe.id));
      setSelectedRecipe(null);
      setNotice("레시피를 삭제했어요.");
    } catch (error) {
      setNotice(getErrorMessage(error));
    } finally {
      setSaving(false);
    }
  };

  const addComment = async () => {
    if (!selectedRecipe || !newCommentText.trim()) {
      setNotice("댓글 내용을 입력해 주세요.");
      return;
    }
    try {
      const comment = await createRecipeComment(selectedRecipe.id, newCommentText.trim());
      const comments = [...selectedRecipe.comments, comment];
      const updated = { ...selectedRecipe, comments, commentCount: comments.length };
      setSelectedRecipe(updated);
      setRecipes((current) => current.map((item) => item.id === updated.id ? updated : item));
      setNewCommentText("");
      setNotice(null);
    } catch (error) {
      setNotice(getErrorMessage(error));
    }
  };

  const pantryNames = ingredients.slice(0, 4).map((item) => item.name).join(", ");

  return (
    <View style={styles.container}>
      <View style={styles.header}>
        <TouchableOpacity onPress={onBack} style={styles.backButton} accessibilityLabel="뒤로 가기">
          <Text style={styles.backButtonText}>‹</Text>
        </TouchableOpacity>
        <View>
          <Text style={styles.eyebrow}>MY KITCHEN</Text>
          <Text style={styles.title}>레시피</Text>
        </View>
        <TouchableOpacity onPress={() => { setLoading(true); void loadRecipes(); }} style={styles.refreshButton}>
          <Text style={styles.refreshText}>새로고침</Text>
        </TouchableOpacity>
      </View>

      <ScrollView style={styles.scroll} contentContainerStyle={styles.scrollContent} showsVerticalScrollIndicator={false}>
        <TouchableOpacity style={styles.createCard} activeOpacity={0.85} onPress={openCreate}>
          <View style={styles.createMark}><Text style={styles.createSymbol}>＋</Text></View>
          <View style={{ flex: 1 }}>
            <Text style={styles.createTitle}>새 레시피 만들기</Text>
            <Text style={styles.createSub}>사진은 선택이고, 글만으로도 등록할 수 있어요.</Text>
          </View>
        </TouchableOpacity>

        <View style={styles.sectionHeader}>
          <View>
            <Text style={styles.eyebrow}>MY RECIPE BOOK</Text>
            <Text style={styles.sectionTitle}>레시피 모음</Text>
          </View>
          <Text style={styles.countText}>{recipes.length}개</Text>
        </View>

        {pantryNames ? <Text style={styles.pantryHint}>냉장고 재료: {pantryNames}</Text> : null}
        <View style={styles.sortRow}>
          <TouchableOpacity style={[styles.sortButton, sortMode === "recent" && styles.sortButtonActive]} onPress={() => setSortMode("recent")}>
            <Text style={[styles.sortText, sortMode === "recent" && styles.sortTextActive]}>최신순</Text>
          </TouchableOpacity>
          <TouchableOpacity style={[styles.sortButton, sortMode === "comments" && styles.sortButtonActive]} onPress={() => setSortMode("comments")}>
            <Text style={[styles.sortText, sortMode === "comments" && styles.sortTextActive]}>댓글순</Text>
          </TouchableOpacity>
        </View>

        {loading ? <ActivityIndicator color="#3a846b" style={styles.loader} /> : sortedRecipes.length === 0 ? (
          <View style={styles.emptyCard}>
            <Text style={styles.emptyTitle}>아직 등록된 레시피가 없어요</Text>
            <Text style={styles.emptyText}>새 레시피를 작성하거나 잠시 후 새로고침해 주세요.</Text>
          </View>
        ) : sortedRecipes.map((recipe) => (
          <TouchableOpacity key={recipe.id} style={styles.recipeCard} activeOpacity={0.9} onPress={() => void openDetails(recipe)}>
            {recipe.image ? (
              <Image source={{ uri: recipe.image }} style={styles.recipeImage} />
            ) : (
              <View style={styles.imagePlaceholder}><Text style={styles.placeholderEmoji}>🍲</Text></View>
            )}
            <View style={styles.recipeCopy}>
              <View style={styles.tagRow}>
                {recipe.tags.slice(0, 2).map((tag) => <Text key={tag} style={styles.tagBadge}>{tag}</Text>)}
                {recipe.source === "user" && <Text style={styles.userBadge}>내 레시피</Text>}
              </View>
              <Text style={styles.recipeTitle} numberOfLines={1}>{recipe.title}</Text>
              <Text style={styles.recipeDescription} numberOfLines={2}>{recipe.description || "레시피 설명이 없습니다."}</Text>
              <Text style={styles.recipeMeta}>⏱ {recipe.time || "시간 미입력"}　💬 {recipe.commentCount}개</Text>
            </View>
            <Text style={styles.cardArrow}>›</Text>
          </TouchableOpacity>
        ))}
        {notice && <Text style={styles.notice}>{notice}</Text>}
        <View style={{ height: 24 }} />
      </ScrollView>

      <Modal visible={isEditorOpen} animationType="slide" transparent>
        <View style={styles.modalOverlay}>
          <View style={styles.modalContainer}>
            <View style={styles.modalHeader}>
              <Text style={styles.modalTitle}>{editingRecipe ? "레시피 수정하기" : "새 레시피 작성"}</Text>
              <TouchableOpacity onPress={() => setIsEditorOpen(false)} accessibilityLabel="작성 닫기">
                <Text style={styles.closeText}>✕</Text>
              </TouchableOpacity>
            </View>
            <ScrollView keyboardShouldPersistTaps="handled" showsVerticalScrollIndicator={false}>
              <Text style={styles.inputLabel}>요리 이름 *</Text>
              <TextInput style={styles.input} placeholder="예: 나만의 김치볶음밥" value={newTitle} onChangeText={setNewTitle} maxLength={100} />
              <Text style={styles.inputLabel}>한 줄 설명</Text>
              <TextInput style={styles.input} placeholder="레시피를 간단히 소개해 주세요" value={newDescription} onChangeText={setNewDescription} maxLength={500} />
              <View style={styles.inputColumns}>
                <View style={{ flex: 1, marginRight: 8 }}>
                  <Text style={styles.inputLabel}>조리 시간</Text>
                  <TextInput style={styles.input} placeholder="15분" value={newTime} onChangeText={setNewTime} maxLength={30} />
                </View>
                <View style={{ flex: 1 }}>
                  <Text style={styles.inputLabel}>칼로리</Text>
                  <TextInput style={styles.input} placeholder="약 450 kcal" value={newCalories} onChangeText={setNewCalories} maxLength={30} />
                </View>
              </View>
              <Text style={styles.inputLabel}>재료 태그 (쉼표로 구분)</Text>
              <TextInput style={styles.input} placeholder="예: 달걀, 당근" value={newTags} onChangeText={setNewTags} />
              <Text style={styles.inputLabel}>조리 순서 (한 줄에 한 단계)</Text>
              <TextInput
                style={[styles.input, styles.multilineInput]}
                placeholder={"1. 재료를 손질해요.\n2. 맛있게 조리해요."}
                value={newSteps}
                onChangeText={setNewSteps}
                multiline
                maxLength={4000}
                textAlignVertical="top"
              />
              <Text style={styles.inputLabel}>대표 사진 (선택)</Text>
              {imageUri ? <Image source={{ uri: imageUri }} style={styles.previewImage} /> : (
                <View style={styles.noImage}><Text style={styles.noImageText}>사진 없이도 레시피를 등록할 수 있어요.</Text></View>
              )}
              <View style={styles.imageActions}>
                <TouchableOpacity style={styles.secondaryButton} onPress={() => void chooseImage()}>
                  <Text style={styles.secondaryButtonText}>{imageUri ? "사진 바꾸기" : "사진 선택"}</Text>
                </TouchableOpacity>
                {imageUri && (
                  <TouchableOpacity style={styles.removeImageButton} onPress={() => {
                    setImageAsset(null);
                    setImageUri(null);
                    setImageRemoved(true);
                  }}>
                    <Text style={styles.removeImageText}>사진 제거</Text>
                  </TouchableOpacity>
                )}
              </View>
              {notice && <Text style={styles.notice}>{notice}</Text>}
              <TouchableOpacity style={[styles.submitButton, saving && styles.disabledButton]} onPress={() => void saveRecipe()} disabled={saving}>
                {saving ? <ActivityIndicator color="#fff" /> : <Text style={styles.submitButtonText}>{editingRecipe ? "수정 완료" : "레시피 등록"}</Text>}
              </TouchableOpacity>
            </ScrollView>
          </View>
        </View>
      </Modal>

      <Modal visible={selectedRecipe !== null} animationType="slide" transparent>
        <View style={styles.modalOverlay}>
          <View style={styles.modalContainer}>
            {selectedRecipe && (
              <>
                <View style={styles.modalHeader}>
                  <Text style={styles.modalTitle} numberOfLines={1}>{selectedRecipe.title}</Text>
                  <TouchableOpacity onPress={() => setSelectedRecipe(null)} accessibilityLabel="상세 닫기">
                    <Text style={styles.closeText}>✕</Text>
                  </TouchableOpacity>
                </View>
                <ScrollView keyboardShouldPersistTaps="handled" showsVerticalScrollIndicator={false}>
                  {selectedRecipe.image ? <Image source={{ uri: selectedRecipe.image }} style={styles.detailImage} /> : (
                    <View style={styles.detailImagePlaceholder}><Text style={styles.placeholderEmoji}>🍲</Text></View>
                  )}
                  <Text style={styles.detailDescription}>{selectedRecipe.description || "레시피 설명이 없습니다."}</Text>
                  <Text style={styles.detailMeta}>⏱ {selectedRecipe.time || "시간 미입력"}　🔥 {selectedRecipe.calories || "칼로리 미입력"}</Text>
                  {selectedRecipe.source === "user" && (
                    <View style={styles.ownerActions}>
                      <TouchableOpacity style={styles.editButton} onPress={() => openEdit(selectedRecipe)}>
                        <Text style={styles.editButtonText}>수정</Text>
                      </TouchableOpacity>
                      <TouchableOpacity style={styles.deleteButton} onPress={() => void removeRecipe(selectedRecipe)}>
                        <Text style={styles.deleteButtonText}>삭제</Text>
                      </TouchableOpacity>
                    </View>
                  )}
                  <Text style={styles.detailSectionTitle}>조리 순서</Text>
                  {selectedRecipe.steps.length ? selectedRecipe.steps.map((step, index) => (
                    <View key={`${selectedRecipe.id}-step-${index}`} style={styles.stepRow}>
                      <Text style={styles.stepNumber}>{index + 1}</Text>
                      <Text style={styles.stepText}>{step}</Text>
                    </View>
                  )) : <Text style={styles.emptyText}>등록된 조리 순서가 없습니다.</Text>}

                  <Text style={styles.detailSectionTitle}>댓글</Text>
                  {loadingComments ? <ActivityIndicator color="#3a846b" /> : selectedRecipe.comments.length ? (
                    selectedRecipe.comments.map((comment) => (
                      <View key={comment.id} style={styles.commentBox}>
                        <Text style={styles.commentAuthor}>{comment.authorNickname}</Text>
                        <Text style={styles.commentText}>{comment.text}</Text>
                      </View>
                    ))
                  ) : <Text style={styles.emptyText}>아직 댓글이 없습니다.</Text>}
                  <View style={styles.commentRow}>
                    <TextInput
                      style={styles.commentInput}
                      placeholder="댓글을 남겨보세요"
                      value={newCommentText}
                      onChangeText={setNewCommentText}
                      maxLength={1000}
                    />
                    <TouchableOpacity style={styles.commentButton} onPress={() => void addComment()}>
                      <Text style={styles.commentButtonText}>등록</Text>
                    </TouchableOpacity>
                  </View>
                  {notice && <Text style={styles.notice}>{notice}</Text>}
                  <View style={{ height: 22 }} />
                </ScrollView>
              </>
            )}
          </View>
        </View>
      </Modal>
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
  refreshButton: { padding: 8 },
  refreshText: { color: "#3a846b", fontSize: 11, fontWeight: "700" },
  scroll: { flex: 1 },
  scrollContent: { paddingHorizontal: 18, paddingTop: 16, paddingBottom: 20 },
  createCard: { flexDirection: "row", alignItems: "center", padding: 14, marginBottom: 20, backgroundColor: "#3a846b", borderRadius: 15 },
  createMark: { width: 35, height: 35, borderRadius: 10, borderWidth: 1, borderColor: "rgba(255,255,255,0.5)", alignItems: "center", justifyContent: "center", marginRight: 12 },
  createSymbol: { color: "#fff", fontSize: 22 },
  createTitle: { color: "#fff", fontSize: 13, fontWeight: "bold" },
  createSub: { color: "rgba(255,255,255,0.78)", fontSize: 9, marginTop: 3 },
  sectionHeader: { flexDirection: "row", alignItems: "flex-end", justifyContent: "space-between", marginBottom: 8 },
  sectionTitle: { fontSize: 17, fontWeight: "bold", color: "#233b35" },
  countText: { color: "#648078", fontSize: 11, fontWeight: "700" },
  pantryHint: { color: "#788983", fontSize: 10, marginBottom: 10 },
  sortRow: { flexDirection: "row", gap: 6, marginBottom: 11 },
  sortButton: { paddingHorizontal: 12, paddingVertical: 7, borderRadius: 8, backgroundColor: "#e9eeeb" },
  sortButtonActive: { backgroundColor: "#fff", borderWidth: 1, borderColor: "#c8dfd5" },
  sortText: { color: "#788983", fontSize: 10 },
  sortTextActive: { color: "#2f745b", fontWeight: "bold" },
  loader: { marginVertical: 28 },
  emptyCard: { padding: 20, alignItems: "center", backgroundColor: "#fff", borderRadius: 14 },
  emptyTitle: { color: "#3a564d", fontSize: 13, fontWeight: "bold" },
  emptyText: { color: "#9aa6a1", fontSize: 11, marginTop: 6 },
  recipeCard: { flexDirection: "row", alignItems: "center", padding: 8, paddingRight: 24, marginBottom: 9, backgroundColor: "#fff", borderWidth: 1, borderColor: "#e0e8e4", borderRadius: 15 },
  recipeImage: { width: 92, height: 82, borderRadius: 11, backgroundColor: "#e6ece8", marginRight: 10 },
  imagePlaceholder: { width: 92, height: 82, borderRadius: 11, backgroundColor: "#e8f0ec", marginRight: 10, alignItems: "center", justifyContent: "center" },
  placeholderEmoji: { fontSize: 32 },
  recipeCopy: { flex: 1, minWidth: 0 },
  tagRow: { flexDirection: "row", alignItems: "center", marginBottom: 4, flexWrap: "wrap" },
  tagBadge: { paddingHorizontal: 6, paddingVertical: 3, marginRight: 4, borderRadius: 99, backgroundColor: "#e8f4ef", color: "#39765f", fontSize: 8 },
  userBadge: { paddingHorizontal: 6, paddingVertical: 3, borderRadius: 99, backgroundColor: "#e0ede6", color: "#2b5c49", fontSize: 8, fontWeight: "bold" },
  recipeTitle: { color: "#233b35", fontSize: 13, fontWeight: "bold", marginBottom: 3 },
  recipeDescription: { color: "#82908b", fontSize: 9, marginBottom: 6 },
  recipeMeta: { color: "#75857f", fontSize: 9, fontWeight: "700" },
  cardArrow: { position: "absolute", right: 9, color: "#81a196", fontSize: 20 },
  notice: { marginTop: 10, padding: 10, borderRadius: 9, backgroundColor: "#fff6e8", color: "#8b6500", fontSize: 11, lineHeight: 16 },
  modalOverlay: { flex: 1, justifyContent: "flex-end", backgroundColor: "rgba(0,0,0,0.5)" },
  modalContainer: { maxHeight: "90%", padding: 20, backgroundColor: "#fff", borderTopLeftRadius: 22, borderTopRightRadius: 22 },
  modalHeader: { flexDirection: "row", alignItems: "center", justifyContent: "space-between", marginBottom: 13 },
  modalTitle: { flex: 1, color: "#233b35", fontSize: 17, fontWeight: "bold", marginRight: 10 },
  closeText: { color: "#888", fontSize: 20, paddingHorizontal: 5 },
  inputLabel: { color: "#3a564d", fontSize: 11, fontWeight: "bold", marginTop: 10, marginBottom: 5 },
  input: { minHeight: 42, paddingHorizontal: 11, paddingVertical: 9, marginBottom: 4, borderWidth: 1, borderColor: "#d8e3de", borderRadius: 10, backgroundColor: "#f7f9f7", color: "#233b35", fontSize: 12 },
  inputColumns: { flexDirection: "row" },
  multilineInput: { height: 92 },
  previewImage: { width: "100%", height: 170, marginTop: 3, borderRadius: 11, backgroundColor: "#e6ece8" },
  noImage: { minHeight: 76, alignItems: "center", justifyContent: "center", borderRadius: 11, backgroundColor: "#f4f7f5" },
  noImageText: { color: "#82908b", fontSize: 11 },
  imageActions: { flexDirection: "row", alignItems: "center", gap: 8, marginTop: 8 },
  secondaryButton: { paddingHorizontal: 13, paddingVertical: 9, borderRadius: 9, backgroundColor: "#e8f4ef" },
  secondaryButtonText: { color: "#2f745b", fontSize: 10, fontWeight: "bold" },
  removeImageButton: { paddingHorizontal: 13, paddingVertical: 9, borderRadius: 9, backgroundColor: "#fceeee" },
  removeImageText: { color: "#b84747", fontSize: 10, fontWeight: "bold" },
  submitButton: { height: 46, justifyContent: "center", alignItems: "center", marginTop: 18, marginBottom: 22, borderRadius: 11, backgroundColor: "#3a846b" },
  submitButtonText: { color: "#fff", fontSize: 12, fontWeight: "bold" },
  disabledButton: { opacity: 0.6 },
  detailImage: { width: "100%", height: 180, marginBottom: 10, borderRadius: 12, backgroundColor: "#eee" },
  detailImagePlaceholder: { width: "100%", height: 130, marginBottom: 10, borderRadius: 12, backgroundColor: "#e8f0ec", alignItems: "center", justifyContent: "center" },
  detailDescription: { color: "#667a72", fontSize: 12, marginBottom: 9 },
  detailMeta: { color: "#75857f", fontSize: 10, fontWeight: "700", paddingBottom: 11, borderBottomWidth: 1, borderBottomColor: "#edf3ef" },
  ownerActions: { flexDirection: "row", gap: 8, marginTop: 11 },
  editButton: { flex: 1, paddingVertical: 9, borderRadius: 8, alignItems: "center", backgroundColor: "#e9f2ee" },
  editButtonText: { color: "#306e57", fontSize: 11, fontWeight: "bold" },
  deleteButton: { flex: 1, paddingVertical: 9, borderRadius: 8, alignItems: "center", backgroundColor: "#fceeee" },
  deleteButtonText: { color: "#b84747", fontSize: 11, fontWeight: "bold" },
  detailSectionTitle: { color: "#233b35", fontSize: 14, fontWeight: "bold", marginTop: 16, marginBottom: 8 },
  stepRow: { flexDirection: "row", alignItems: "flex-start", marginBottom: 8 },
  stepNumber: { width: 20, height: 20, marginRight: 8, borderRadius: 10, textAlign: "center", textAlignVertical: "center", backgroundColor: "#dceee6", color: "#32745d", fontSize: 10, fontWeight: "bold", overflow: "hidden" },
  stepText: { flex: 1, color: "#334c44", fontSize: 12, lineHeight: 18 },
  commentBox: { padding: 10, marginBottom: 6, borderRadius: 10, backgroundColor: "#f7f9f7" },
  commentAuthor: { color: "#3a564d", fontSize: 10, fontWeight: "bold", marginBottom: 2 },
  commentText: { color: "#4f635c", fontSize: 11 },
  commentRow: { flexDirection: "row", marginTop: 10 },
  commentInput: { flex: 1, height: 40, marginRight: 8, paddingHorizontal: 10, borderWidth: 1, borderColor: "#d8e3de", borderRadius: 9, backgroundColor: "#f7f9f7", color: "#233b35", fontSize: 11 },
  commentButton: { paddingHorizontal: 14, justifyContent: "center", alignItems: "center", borderRadius: 9, backgroundColor: "#3a846b" },
  commentButtonText: { color: "#fff", fontSize: 10, fontWeight: "bold" },
});
