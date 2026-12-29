# Not So Friendly Ships

![Not So Friendly Ships](src/main/resources/logo.png)

[Small Ships](https://github.com/talhanation/smallships)와 [Not So Small Ships](https://github.com/neighborsbear/NotSoSmallShips)를 쓰는 해적선 모드 (Minecraft 1.21.1, NeoForge). 항해하다 보면 멀리서 그리 친절하지 않은 돛이 다가옵니다.

## 만나는 곳
- 해적이 다니는 바다는 월드마다 정해져 있습니다. 한 번 겪은 바다는 언제나 그런 바다입니다. [Boundless Atlas](https://github.com/neighborsbear/BoundlessAtlas)가 있으면 만난 사람의 지도책에 저절로 표시됩니다.
- 시작점에서 3,000블록 안은 안전합니다. 쫓기다가 이 안으로 들어와도 놓아줍니다.
- 돛을 올리고 나아가는 배만 만납니다. 노 젓는 배, 바닐라 보트, 크리에이티브 플레이어는 건드리지 않습니다.
- 한 번 만난 사람은 40분 동안 다시 만나지 않습니다.

## 만난 다음
- 달아나기, 싸우기, 싸우지 않고 벗어나기가 모두 됩니다. 방법은 바다에서 찾아보세요.
- 해적도 플레이어와 같은 배, 같은 바람, 같은 대포로 싸웁니다. 배에 뛰어드는 해적도 있습니다.
- 선원은 좀비와 스켈레톤을 바탕으로 한 언데드이고, 바다의 기후에 따라 종류가 다릅니다. 물에 잠긴 드라운드와 스켈레톤 해적도 있습니다.
- 이기면 짐칸이 열립니다. 해적의 배는 몰 수 없고, 오래 두면 가라앉습니다.
- 해적의 포탄은 블록을 부수지 않습니다.
- 해적 무리는 12가지이고 저마다 배, 싸우는 방식, 짐이 다릅니다. 무엇이 있는지는 적지 않습니다.

## 가라앉은 배
- 배가 가라앉으면 마지막에 탔던 사람에게 자리를 알려 줍니다. 짐은 배와 함께 바다 밑에 남습니다.
- 가라앉은 배는 120분 동안 남고(가까이에 사람이 있는 시간만 셈), 그 위로 거품이 올라옵니다. 웅크린 채 우클릭하면 짐칸이 열립니다.
- Boundless Atlas가 있으면 지도책과 실제 바다에 표시되고, 짐을 다 건지면 지워집니다.
- `/notsofriendlyships logbook`: 가라앉은 배와 해적을 만난 바다의 자리를 봅니다 (누구나).

## 바다 밑
- 해적이 다니는 바다에서는 바다 밑에서도 싸움이 벌어집니다. 어떤 때인지는 적지 않습니다.
- 물에 잠긴 해적은 물속을 헤엄쳐 쫓아오고, 포수의 화살은 물속에서도 느려지지 않습니다. 배가 가라앉아도 싸움을 멈추지 않습니다.
- 만날 확률과 쉬는 시간을 설정에서 바꾸거나 아예 끌 수 있습니다.

## 서버 설정
`notsofriendlyships-server.toml`에서 안전한 거리, 해적 바다의 비율, 만날 확률, 쉬는 시간, 동시에 나오는 배의 수(접속한 사람당 1척, 세계 전체는 4~16척), 포격 간격, 포탄의 블록 파괴, 배 빼앗기, 가라앉은 배가 남는 시간 등을 바꿀 수 있습니다. 해적은 서버의 시뮬레이션 거리 안에서 나타나므로 7 이상이어야 합니다.

- `/notsofriendlyships summon`: 타고 있는 배 앞에 해적을 부릅니다 (관리자).
- `/notsofriendlyships waters`: 지금 있는 곳이 해적 바다인지 알려 줍니다 (관리자, 스포일러).
- `/notsofriendlyships clear`: 떠 있는 해적선을 모두 치웁니다 (관리자).

해적 무리는 데이터팩(`data/<이름>/pirate_crews`)으로 더하거나 바꿀 수 있습니다. [Open Parties and Claims](https://www.curseforge.com/minecraft/mc-mods/open-parties-and-claims)가 있으면 주인 있는 땅에서는 나타나지도 쏘지도 않습니다.

## 필요한 모드
Small Ships 2.0.2 이상, Not So Small Ships 1.0.0 이상 (1.21.1). 두 모드의 파일은 들어 있지 않습니다.

## 다른 모드에서 쓰기
`com.neighborsbear.notsofriendlyships.sea.PirateWaters`의 `nearest(level, x, z, regions)`는 가까운 해적 바다의 가운데를, `contains(level, x, z)`는 그 자리가 해적 바다인지를 알려 줍니다.

라이선스: [MIT](LICENSE). 로고는 게임에서 찍은 장면이며, 글꼴은 Anton(SIL OFL)입니다.
